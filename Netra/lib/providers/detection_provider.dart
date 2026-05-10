import 'dart:async';
import 'dart:typed_data';
import 'package:camera/camera.dart';
import 'package:flutter/material.dart';
import 'package:flutter/foundation.dart';
import 'package:permission_handler/permission_handler.dart';
import '../models/detection_result.dart';
import '../services/detection_service.dart';
import 'settings_provider.dart';

class DetectionProvider extends ChangeNotifier {
  final DetectionService _detectionService = DetectionService();
  final SettingsProvider _settingsProvider;

  CameraController? _cameraController;
  Timer? _detectionTimer;
  bool _isProcessing = false;

  DetectionResult? _lastResult;
  String? _lastSpokenAlert;
  bool _hasError = false;
  String _errorMessage = "";
  DateTime? _lastLowLightSpoken;

  DetectionResult? get lastResult => _lastResult;
  bool get isReady => _cameraController?.value.isInitialized ?? false;
  bool get hasError => _hasError;
  String get errorMessage => _errorMessage;
  CameraController? get cameraController => _cameraController;

  DetectionProvider(this._settingsProvider);

  // ✅ Initialize Camera
  Future<void> initCamera() async {
    if (_cameraController != null && _cameraController!.value.isInitialized) return;

    try {
      _hasError = false;
      _errorMessage = "";

      if (!kIsWeb) {
        var status = await Permission.camera.request();
        if (!status.isGranted) {
          _hasError = true;
          _errorMessage = "Camera permission denied.";
          notifyListeners();
          return;
        }
      }

      final cameras = await availableCameras();
      if (cameras.isEmpty) {
        _hasError = true;
        _errorMessage = "No cameras found.";
        notifyListeners();
        return;
      }

      _cameraController = CameraController(
        cameras.first,
        ResolutionPreset.medium,
        enableAudio: false,
      );

      await _cameraController!.initialize();
      notifyListeners();
    } catch (e) {
      debugPrint("Camera init error: $e");
      _hasError = true;
      _errorMessage = "Camera Error: $e";
      notifyListeners();
    }
  }

  // ✅ Start Detection Loop
  void startDetection() {
    _detectionTimer?.cancel();

    _detectionTimer = Timer.periodic(
      const Duration(seconds: 2),
      (timer) async {
        if (_isProcessing) return;
        if (!isReady) return;

        _isProcessing = true;

        try {
          DetectionResult? result;

          final frame = await _cameraController!.takePicture();
          result = await _detectionService.detectFrame(frame);

          if (result != null) {
            print('[DetectionProvider] Got result: "${result.topAlert}"');
            _lastResult = result;
            notifyListeners();

            // 🔊 Avoid repeating same alert
            if (_lastSpokenAlert != result.topAlert && result.topAlert.isNotEmpty) {
              _settingsProvider.ttsService.speakAlert(result.topAlert);
              _lastSpokenAlert = result.topAlert;
            }

            // 🔊 Low light warning
            if (result.lowLight) {
              final now = DateTime.now();
              if (_lastLowLightSpoken == null || now.difference(_lastLowLightSpoken!).inSeconds > 10) {
                _settingsProvider.ttsService.speakAlert("Low light detected");
                _lastLowLightSpoken = now;
              }
            }
          } else {
            print('[DetectionProvider] result was null');
          }
        } catch (e) {
          debugPrint('[DetectionProvider] Detection error: $e');
        } finally {
          _isProcessing = false;
        }
      },
    );
  }

  // ✅ Pause Detection
  void pauseDetection() {
    _detectionTimer?.cancel();
  }

  // ✅ Cleanup
  @override
  void dispose() {
    _detectionTimer?.cancel();
    _cameraController?.dispose();
    super.dispose();
  }
}