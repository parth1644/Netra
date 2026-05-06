import 'dart:convert';
import 'package:http/http.dart' as http;
import 'package:shared_preferences/shared_preferences.dart';
import 'package:uuid/uuid.dart';
import '../config/api_config.dart';

class AuthService {
  static const String _deviceIdKey = 'device_id';
  static const String _jwtKey = 'jwt';

  Future<String?> getDeviceId() async {
    final prefs = await SharedPreferences.getInstance();
    return prefs.getString(_deviceIdKey);
  }

  Future<String?> getJwt() async {
    final prefs = await SharedPreferences.getInstance();
    return prefs.getString(_jwtKey);
  }

  Future<bool> isAuthenticated() async {
    final jwt = await getJwt();
    return jwt != null && jwt.isNotEmpty;
  }

  Future<bool> registerDevice() async {
    try {
      final prefs = await SharedPreferences.getInstance();
      String? deviceId = prefs.getString(_deviceIdKey);
      if (deviceId == null) {
        deviceId = const Uuid().v4();
        await prefs.setString(_deviceIdKey, deviceId);
      }

      final response = await http.post(
        Uri.parse(ApiConfig.authRegister),
        headers: {'Content-Type': 'application/json'},
        body: jsonEncode({'deviceId': deviceId}),
      ).timeout(const Duration(seconds: 5));

      if (response.statusCode == 200) {
        final token = jsonDecode(response.body)['token'];
        await prefs.setString(_jwtKey, token);
        return true;
      }
      return false;
    } catch (e) {
      return false;
    }
  }

  Future<bool> verifyHealth() async {
    try {
      final response = await http.get(
        Uri.parse(ApiConfig.health),
      ).timeout(const Duration(seconds: 5));

      return response.statusCode == 200;
    } catch (e) {
      return false;
    }
  }
}
