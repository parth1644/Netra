import 'dart:async';
import 'package:camera/camera.dart';
import 'package:flutter/material.dart';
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

  DetectionResult? get lastResult => _lastResult;
  bool get isReady => _cameraController?.value.isInitialized ?? false;
  CameraController? get cameraController => _cameraController;

  DetectionProvider(this._settingsProvider);

  // ✅ Initialize Camera
  Future<void> initCamera() async {
    if (_cameraController != null && _cameraController!.value.isInitialized) return;

    final cameras = await availableCameras();
    if (cameras.isEmpty) return;

    _cameraController = CameraController(
      cameras.first,
      ResolutionPreset.medium,
      enableAudio: false,
    );

    try {
      await _cameraController!.initialize();
      notifyListeners();
    } catch (e) {
      debugPrint("Camera init error: $e");
    }
  }

  // ✅ Start Detection Loop
  void startDetection() {
    _detectionTimer?.cancel();

    _detectionTimer = Timer.periodic(
      const Duration(seconds: 2), // slightly increased for stability
      (timer) async {
        if (_isProcessing || !isReady) return;

        _isProcessing = true;

        try {
          final frame = await _cameraController!.takePicture();
          final result = await _detectionService.detectFrame(frame);

          if (result != null) {
            _lastResult = result;
            notifyListeners();

            // 🔊 Avoid repeating same alert
            if (_lastSpokenAlert != result.topAlert) {
              _settingsProvider.ttsService.speakAlert(result.topAlert);
              _lastSpokenAlert = result.topAlert;
            }

            // 🔊 Low light warning
            if (result.lowLight) {
              _settingsProvider.ttsService
                  .speakAlert("Low light detected");
            }
          }
        } catch (e) {
          debugPrint("Detection error: $e");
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