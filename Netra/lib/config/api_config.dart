import 'package:flutter/foundation.dart';

class ApiConfig {
  static String baseUrl = kIsWeb ? 'http://127.0.0.1:8080' : 'http://10.0.2.2:8080'; // 10.0.2.2 is default for Android emulator
  
  static String get authRegister => '$baseUrl/api/auth/register';
  static String get health => '$baseUrl/api/health';
  static String get detectBase64 => '$baseUrl/api/detect/base64';
  static String get detectAnalytics => '$baseUrl/api/detect/analytics';
  static String get history => '$baseUrl/api/history';
  static String historyById(String id) => '$baseUrl/api/history/$id';
  static String get historyClear => '$baseUrl/api/history/clear';
  static String get settings => '$baseUrl/api/settings';
}
