import 'dart:convert';
import 'package:camera/camera.dart';
import 'package:http/http.dart' as http;
import '../config/api_config.dart';
import '../models/detection_result.dart';
import 'auth_service.dart';

class DetectionService {
  final AuthService _authService = AuthService();

  Future<DetectionResult?> detectFrame(XFile frame) async {
    try {
      final jwt = await _authService.getJwt();
      if (jwt == null) return null;

      final request = http.MultipartRequest('POST', Uri.parse('${ApiConfig.baseUrl}/api/detect'));
      request.headers['Authorization'] = 'Bearer $jwt';

      final bytes = await frame.readAsBytes();
      request.files.add(
        http.MultipartFile.fromBytes(
          'image',
          bytes,
          filename: 'frame.jpg',
        ),
      );

      final streamedResponse = await request.send().timeout(const Duration(seconds: 5));
      final response = await http.Response.fromStream(streamedResponse);

      if (response.statusCode == 200) {
        return DetectionResult.fromJson(jsonDecode(response.body));
      } else if (response.statusCode == 401) {
        throw Exception('Unauthorized');
      }
      return null;
    } catch (e) {
      print('Detection error: $e');
      return null;
    }
  }

  Future<Map<String, dynamic>?> getAnalytics() async {
    try {
      final jwt = await _authService.getJwt();
      if (jwt == null) return null;

      final response = await http.get(
        Uri.parse(ApiConfig.detectAnalytics),
        headers: {
          'Authorization': 'Bearer $jwt',
          'Content-Type': 'application/json',
        },
      ).timeout(const Duration(seconds: 5));

      if (response.statusCode == 200) {
        return jsonDecode(response.body);
      }
      return null;
    } catch (e) {
      return null;
    }
  }
}
