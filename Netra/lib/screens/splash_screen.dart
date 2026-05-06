import 'package:flutter/material.dart';
import 'package:provider/provider.dart';
import 'package:go_router/go_router.dart';
import 'package:permission_handler/permission_handler.dart';
import '../providers/auth_provider.dart';
import '../providers/settings_provider.dart';
import '../providers/detection_provider.dart';

class SplashScreen extends StatefulWidget {
  const SplashScreen({super.key});

  @override
  State<SplashScreen> createState() => _SplashScreenState();
}

class _SplashScreenState extends State<SplashScreen> {
  bool _isReady = false;

  @override
  void initState() {
    super.initState();
    WidgetsBinding.instance.addPostFrameCallback((_) {
      _initApp();
    });
  }

  Future<void> _initApp() async {
    final authProvider =
        Provider.of<AuthProvider>(context, listen: false);
    await authProvider.init();

    if (mounted) {
      if (authProvider.isAuthenticated) {
        setState(() {
          _isReady = true;
        });
      }
    }
  }

  Future<void> _startApp() async {
    if (mounted) {
      // Play a welcome sound to unlock browser audio autoplay
      final settings = Provider.of<SettingsProvider>(context, listen: false);
      settings.ttsService.speakAlert("Netra is ready. Starting camera.");
      
      // Initialize camera directly on the button click (triggers permission prompt correctly on web)
      final detection = Provider.of<DetectionProvider>(context, listen: false);
      await detection.initCamera();

      // Navigate to camera screen
      if (mounted) {
        context.go('/camera');
      }
    }
  }

  @override
  Widget build(BuildContext context) {
    final authProvider = context.watch<AuthProvider>();

    return Scaffold(
      backgroundColor: Colors.black,
      body: Center(
        child: (!_isReady && authProvider.isLoading)
            ? Column(
                mainAxisAlignment: MainAxisAlignment.center,
                children: [
                  Semantics(
                    label: 'Netra App Logo',
                    child: Text('👁️', style: TextStyle(fontSize: 80)),
                  ),
                  SizedBox(height: 20),
                  Text(
                    'Netra',
                    style: TextStyle(
                        fontSize: 32,
                        fontWeight: FontWeight.bold,
                        color: Colors.white),
                  ),
                  SizedBox(height: 40),
                  CircularProgressIndicator(color: Colors.amber),
                ],
              )
            : _isReady
                ? Column(
                    mainAxisAlignment: MainAxisAlignment.center,
                    children: [
                      const Text('Netra is Ready',
                          style: TextStyle(fontSize: 24, color: Colors.white)),
                      const SizedBox(height: 30),
                      ElevatedButton(
                        style: ElevatedButton.styleFrom(
                          padding: const EdgeInsets.symmetric(horizontal: 40, vertical: 20),
                          backgroundColor: Colors.amber,
                        ),
                        onPressed: _startApp,
                        child: const Text('Start Navigation',
                            style: TextStyle(fontSize: 24, color: Colors.black, fontWeight: FontWeight.bold)),
                      )
                    ],
                  )
                : Column(
                    mainAxisAlignment: MainAxisAlignment.center,
                    children: [
                      const Text('Cannot connect to server',
                          style: TextStyle(fontSize: 24, color: Colors.white)),
                      const SizedBox(height: 20),
                      ElevatedButton(
                        onPressed: _initApp,
                        child: const Text('Retry', style: TextStyle(fontSize: 20)),
                      )
                    ],
                  ),
      ),
    );
  }
}