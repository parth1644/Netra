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
    return DetectionResult(
      topAlert: json['topAlert'] ?? '',
      detections: (json['detections'] as List<dynamic>?)
              ?.map((e) => Detection.fromJson(e))
              .toList() ??
          [],
      lowLight: json['lowLight'] ?? false,
      timestamp: json['timestamp'] != null
          ? DateTime.parse(json['timestamp'])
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
