class DetectionHistoryItem {
  final String id;
  final String label;
  final double distance;
  final String dangerLevel;
  final DateTime timestamp;

  DetectionHistoryItem({
    required this.id,
    required this.label,
    required this.distance,
    required this.dangerLevel,
    required this.timestamp,
  });

  factory DetectionHistoryItem.fromJson(Map<String, dynamic> json) {
    return DetectionHistoryItem(
      id: json['id']?.toString() ?? '',
      label: json['objectDetected'] ?? json['label'] ?? '',
      distance: (json['distance'] ?? 0.0).toDouble(), // Distance not sent in list summary ATM
      dangerLevel: json['dangerLevel'] ?? (json['isDangerObject'] == true ? 'HIGH' : 'LOW'),
      timestamp: json['createdAt'] != null
          ? DateTime.parse(json['createdAt'])
          : (json['timestamp'] != null
              ? DateTime.parse(json['timestamp'])
              : DateTime.now()),
    );
  }
}
