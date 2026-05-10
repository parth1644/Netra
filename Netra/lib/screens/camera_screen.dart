import 'package:flutter/material.dart';
import 'package:flutter/foundation.dart';
import 'package:provider/provider.dart';
import 'package:go_router/go_router.dart';
import 'package:camera/camera.dart';
import '../providers/detection_provider.dart';

class CameraScreen extends StatefulWidget {
  const CameraScreen({super.key});

  @override
  State<CameraScreen> createState() => _CameraScreenState();
}

class _CameraScreenState extends State<CameraScreen> with WidgetsBindingObserver {
  late DetectionProvider _detectionProvider;

  @override
  void initState() {
    super.initState();
    WidgetsBinding.instance.addObserver(this);
    _detectionProvider = Provider.of<DetectionProvider>(context, listen: false);
    _initAndStart();
  }

  Future<void> _initAndStart() async {
    await _detectionProvider.initCamera();
    _detectionProvider.startDetection();
  }

  @override
  void didChangeAppLifecycleState(AppLifecycleState state) {
    if (state == AppLifecycleState.paused) {
      _detectionProvider.pauseDetection();
    } else if (state == AppLifecycleState.resumed) {
      _detectionProvider.startDetection();
    }
  }

  @override
  void dispose() {
    WidgetsBinding.instance.removeObserver(this);
    _detectionProvider.pauseDetection();
    super.dispose();
  }

  @override
  Widget build(BuildContext context) {
    return Scaffold(
      backgroundColor: Colors.black,
      body: Consumer<DetectionProvider>(
        builder: (context, provider, child) {
          if (provider.hasError) {
            return Center(
              child: Padding(
                padding: const EdgeInsets.all(16.0),
                child: Text(
                  provider.errorMessage,
                  style: const TextStyle(color: Colors.red, fontSize: 18),
                  textAlign: TextAlign.center,
                ),
              ),
            );
          }
          // Show spinner while camera initializes
          if (!provider.isReady) {
            return const Center(child: CircularProgressIndicator(color: Colors.amber));
          }

          final alert = provider.lastResult?.topAlert ?? 'Scanning...';
          final isLowLight = provider.lastResult?.lowLight ?? false;

          return Stack(
            fit: StackFit.expand,
            children: [
              // Use CameraPreview on all platforms (including Web)
              if (provider.cameraController != null)
                CameraPreview(provider.cameraController!)
              else
                Container(
                  decoration: const BoxDecoration(
                    gradient: LinearGradient(
                      begin: Alignment.topCenter,
                      end: Alignment.bottomCenter,
                      colors: [Color(0xFF0D0D0D), Color(0xFF1A1A2E)],
                    ),
                  ),
                  child: Center(
                    child: Column(
                      mainAxisSize: MainAxisSize.min,
                      children: [
                        Icon(Icons.videocam,
                            color: Colors.amber.withOpacity(0.4), size: 80),
                        const SizedBox(height: 12),
                        Text(
                          'AI Detection Active',
                          style: TextStyle(
                              color: Colors.amber.withOpacity(0.6),
                              fontSize: 18),
                        ),
                      ],
                    ),
                  ),
                ),
              if (isLowLight)
                Positioned(
                  top: 50,
                  left: 20,
                  right: 20,
                  child: Semantics(
                    label: 'Low light warning',
                    child: Container(
                      padding: const EdgeInsets.all(12),
                      decoration: BoxDecoration(
                        color: Colors.orange.withOpacity(0.8),
                        borderRadius: BorderRadius.circular(8),
                      ),
                      child: const Text(
                        '⚠️ Low Light',
                        style: TextStyle(
                            fontSize: 24,
                            fontWeight: FontWeight.bold,
                            color: Colors.white),
                        textAlign: TextAlign.center,
                      ),
                    ),
                  ),
                ),
              Positioned(
                bottom: 0,
                left: 0,
                right: 0,
                child: Semantics(
                  label: alert,
                  child: Container(
                    padding: const EdgeInsets.symmetric(vertical: 24, horizontal: 16),
                    color: Colors.black.withOpacity(0.7),
                    child: Text(
                      alert,
                      style: const TextStyle(
                          fontSize: 24,
                          fontWeight: FontWeight.bold,
                          color: Colors.white),
                      textAlign: TextAlign.center,
                    ),
                  ),
                ),
              ),
            ],
          );
        },
      ),
      bottomNavigationBar: BottomNavigationBar(
  backgroundColor: Colors.black,
  selectedItemColor: Colors.amber,
  unselectedItemColor: Colors.grey,
  currentIndex: 0,
  type: BottomNavigationBarType.fixed,
  items: [
    BottomNavigationBarItem(
      icon: Icon(Icons.camera),
      label: 'Camera',
    ),
    BottomNavigationBarItem(
      icon: Icon(Icons.history),
      label: 'History',
    ),
    BottomNavigationBarItem(
      icon: Icon(Icons.analytics),
      label: 'Analytics',
    ),
    BottomNavigationBarItem(
      icon: Icon(Icons.settings),
      label: 'Settings',
    ),
  ],
  onTap: (index) {
    if (index == 1) context.push('/history');
    if (index == 2) context.push('/analytics');
    if (index == 3) context.push('/settings');
  },
),
    );
  }
}
