class UserSettings {
  final int speechRate; // 50–300
  final int volume; // 0–100
  final bool vibration;

  UserSettings({
    required this.speechRate,
    required this.volume,
    required this.vibration,
  });

  factory UserSettings.fromJson(Map<String, dynamic> json) {
    return UserSettings(
      speechRate: json['speechRate'] ?? 150,
      volume: json['volume'] ?? 80,
      vibration: json['vibration'] ?? true,
    );
  }

  Map<String, dynamic> toJson() {
    return {
      'speechRate': speechRate,
      'volume': volume,
      'vibration': vibration,
    };
  }

  UserSettings copyWith({
    int? speechRate,
    int? volume,
    bool? vibration,
  }) {
    return UserSettings(
      speechRate: speechRate ?? this.speechRate,
      volume: volume ?? this.volume,
      vibration: vibration ?? this.vibration,
    );
  }
}
