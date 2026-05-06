import 'dart:convert';
import 'package:http/http.dart' as http;
import '../config/api_config.dart';
import '../models/user_settings.dart';
import 'auth_service.dart';

class SettingsService {
  final AuthService _authService = AuthService();

  Future<UserSettings?> getSettings() async {
    try {
      final jwt = await _authService.getJwt();
      if (jwt == null) return null;

      final response = await http.get(
        Uri.parse(ApiConfig.settings),
        headers: {
          'Authorization': 'Bearer $jwt',
          'Content-Type': 'application/json',
        },
      ).timeout(const Duration(seconds: 5));

      if (response.statusCode == 200) {
        return UserSettings.fromJson(jsonDecode(response.body));
      }
      return null;
    } catch (e) {
      return null;
    }
  }

  Future<bool> updateSettings(UserSettings settings) async {
    try {
      final jwt = await _authService.getJwt();
      if (jwt == null) return false;

      final response = await http.put(
        Uri.parse(ApiConfig.settings),
        headers: {
          'Authorization': 'Bearer $jwt',
          'Content-Type': 'application/json',
        },
        body: jsonEncode(settings.toJson()),
      ).timeout(const Duration(seconds: 5));

      return response.statusCode == 200;
    } catch (e) {
      return false;
    }
  }
}
