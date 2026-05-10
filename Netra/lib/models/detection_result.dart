class DetectionResult {
  final String topAlert;
  final List<Detection> detections;
  final bool lowLight;
  final DateTime timestamp;

  DetectionResult({
    required this.topAlert,
    required this.detections,
    required this.lowLight,
    required this.timestamp,
  });

  factory DetectionResult.fromJson(Map<String, dynamic> json) {
    // Spring Boot (Jackson camelCase) → topPriorityAlert
    // Python mock (snake_case)        → top_alert
    // Fallback chain covers all cases
    String alert =
        json['topPriorityAlert'] as String? ??
        json['top_alert'] as String? ??
        json['topAlert'] as String? ??
        json['alert'] as String? ??
        'Object detected';

    print('[DetectionResult] RAW JSON keys: ${json.keys.toList()}');
    print('[DetectionResult] top_alert resolved to: "$alert"');

    bool lowLight = 
        json['lowLight'] as bool? ??
        json['low_light'] as bool? ??
        false;

    return DetectionResult(
      topAlert: alert,
      detections: (json['detections'] as List<dynamic>?)
              ?.map((e) => Detection.fromJson(e))
              .toList() ??
          [],
      lowLight: lowLight,
      timestamp: json['timestamp'] != null
          ? DateTime.parse(json['timestamp'] as String)
          : DateTime.now(),
    );
  }
}

class Detection {
  final String label;
  final double confidence;
  final double distance;
  final String dangerLevel; // "HIGH", "MEDIUM", "LOW"

  Detection({
    required this.label,
    required this.confidence,
    required this.distance,
    required this.dangerLevel,
  });

  factory Detection.fromJson(Map<String, dynamic> json) {
    return Detection(
      label: json['label'] ?? '',
      confidence: (json['confidence'] ?? 0.0).toDouble(),
      distance: (json['distance'] ?? 0.0).toDouble(),
      dangerLevel: json['dangerLevel'] ?? 'LOW',
    );
  }
}
