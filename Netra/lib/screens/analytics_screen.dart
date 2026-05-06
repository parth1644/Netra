import 'package:flutter/material.dart';
import '../services/detection_service.dart';

class AnalyticsScreen extends StatefulWidget {
  const AnalyticsScreen({super.key});

  @override
  State<AnalyticsScreen> createState() => _AnalyticsScreenState();
}

class _AnalyticsScreenState extends State<AnalyticsScreen> {
  final DetectionService _detectionService = DetectionService();
  int _dangerCount = 0;
  bool _loading = true;

  @override
  void initState() {
    super.initState();
    _loadAnalytics();
  }

  Future<void> _loadAnalytics() async {
    setState(() => _loading = true);
    final data = await _detectionService.getAnalytics();
    setState(() {
      _dangerCount = (data?['dangerCount'] as int?) ?? 0;
      _loading = false;
    });
  }

  @override
  Widget build(BuildContext context) {
    return Scaffold(
      appBar: AppBar(
        title: const Text('Analytics', style: TextStyle(fontSize: 24)),
        actions: [
          IconButton(
            icon: Semantics(
              label: 'Refresh',
              child: const Icon(Icons.refresh),
            ),
            onPressed: _loadAnalytics,
          )
        ],
      ),
      body: _loading
          ? const Center(child: CircularProgressIndicator(color: Colors.amber))
          : Center(
              child: Padding(
                padding: const EdgeInsets.all(24.0),
                child: Semantics(
                  label: 'Analytics Summary. $_dangerCount danger detections in last 24 hours.',
                  child: Card(
                    color: Colors.amber.withOpacity(0.2),
                    child: Padding(
                      padding: const EdgeInsets.all(32.0),
                      child: Text(
                        '⚠️ $_dangerCount danger detections in last 24h',
                        style: const TextStyle(
                          fontSize: 32,
                          fontWeight: FontWeight.bold,
                          color: Colors.amber,
                        ),
                        textAlign: TextAlign.center,
                      ),
                    ),
                  ),
                ),
              ),
            ),
    );
  }
}