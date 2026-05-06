import 'dart:convert';
import 'package:http/http.dart' as http;
import '../config/api_config.dart';
import '../models/detection_history.dart';
import 'auth_service.dart';

class HistoryService {
  final AuthService _authService = AuthService();

  Future<List<DetectionHistoryItem>> getHistory() async {
    try {
      final jwt = await _authService.getJwt();
      if (jwt == null) return [];

      final response = await http.get(
        Uri.parse(ApiConfig.history),
        headers: {
          'Authorization': 'Bearer $jwt',
          'Content-Type': 'application/json',
        },
      ).timeout(const Duration(seconds: 5));

      if (response.statusCode == 200) {
        final List<dynamic> data = jsonDecode(response.body);
        return data.map((e) => DetectionHistoryItem.fromJson(e)).toList();
      }
      return [];
    } catch (e) {
      return [];
    }
  }

  Future<bool> deleteHistoryItem(String id) async {
    try {
      final jwt = await _authService.getJwt();
      if (jwt == null) return false;

      final response = await http.delete(
        Uri.parse(ApiConfig.historyById(id)),
        headers: {
          'Authorization': 'Bearer $jwt',
          'Content-Type': 'application/json',
        },
      ).timeout(const Duration(seconds: 5));

      return response.statusCode == 200;
    } catch (e) {
      return false;
    }
  }

  Future<bool> clearHistory() async {
    try {
      final jwt = await _authService.getJwt();
      if (jwt == null) return false;

      final response = await http.delete(
        Uri.parse(ApiConfig.historyClear),
        headers: {
          'Authorization': 'Bearer $jwt',
          'Content-Type': 'application/json',
        },
      ).timeout(const Duration(seconds: 5));

      return response.statusCode == 200;
    } catch (e) {
      return false;
    }
  }
}
