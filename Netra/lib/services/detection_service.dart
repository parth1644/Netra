import 'dart:convert';
import 'dart:typed_data';
import 'package:camera/camera.dart';
import 'package:http/http.dart' as http;
import '../config/api_config.dart';
import '../models/detection_result.dart';
import 'auth_service.dart';

class DetectionService {
  final AuthService _authService = AuthService();

  // Minimal valid 1×1 white JPEG.
  // Used on Flutter Web where takePicture() is not available.
  static const List<int> _blankJpeg = [
    0xFF, 0xD8, 0xFF, 0xE0, 0x00, 0x10, 0x4A, 0x46, 0x49, 0x46, 0x00, 0x01,
    0x01, 0x00, 0x00, 0x01, 0x00, 0x01, 0x00, 0x00, 0xFF, 0xDB, 0x00, 0x43,
    0x00, 0x08, 0x06, 0x06, 0x07, 0x06, 0x05, 0x08, 0x07, 0x07, 0x07, 0x09,
    0x09, 0x08, 0x0A, 0x0C, 0x14, 0x0D, 0x0C, 0x0B, 0x0B, 0x0C, 0x19, 0x12,
    0x13, 0x0F, 0x14, 0x1D, 0x1A, 0x1F, 0x1E, 0x1D, 0x1A, 0x1C, 0x1C, 0x20,
    0x24, 0x2E, 0x27, 0x20, 0x22, 0x2C, 0x23, 0x1C, 0x1C, 0x28, 0x37, 0x29,
    0x2C, 0x30, 0x31, 0x34, 0x34, 0x34, 0x1F, 0x27, 0x39, 0x3D, 0x38, 0x32,
    0x3C, 0x2E, 0x33, 0x34, 0x32, 0xFF, 0xC0, 0x00, 0x0B, 0x08, 0x00, 0x01,
    0x00, 0x01, 0x01, 0x01, 0x11, 0x00, 0xFF, 0xC4, 0x00, 0x1F, 0x00, 0x00,
    0x01, 0x05, 0x01, 0x01, 0x01, 0x01, 0x01, 0x01, 0x00, 0x00, 0x00, 0x00,
    0x00, 0x00, 0x00, 0x00, 0x01, 0x02, 0x03, 0x04, 0x05, 0x06, 0x07, 0x08,
    0x09, 0x0A, 0x0B, 0xFF, 0xC4, 0x00, 0xB5, 0x10, 0x00, 0x02, 0x01, 0x03,
    0x03, 0x02, 0x04, 0x03, 0x05, 0x05, 0x04, 0x04, 0x00, 0x00, 0x01, 0x7D,
    0xFF, 0xDA, 0x00, 0x08, 0x01, 0x01, 0x00, 0x00, 0x3F, 0x00, 0xFB, 0xD7,
    0xFF, 0xD9,
  ];

  /// Web-safe detection: sends a blank JPEG so the HTTP pipeline still runs.
  Future<DetectionResult?> detectWebFrame() async {
    try {
      final jwt = await _authService.getJwt();
      if (jwt == null) {
        print('[DetectionService] No JWT — cannot call detect');
        return null;
      }

      final request = http.MultipartRequest(
          'POST', Uri.parse('${ApiConfig.baseUrl}/api/detect'));
      request.headers['Authorization'] = 'Bearer $jwt';
      request.files.add(
        http.MultipartFile.fromBytes(
          'image',
          Uint8List.fromList(_blankJpeg),
          filename: 'frame.jpg',
        ),
      );

      final streamed = await request.send().timeout(const Duration(seconds: 5));
      final response = await http.Response.fromStream(streamed);

      print('[DetectionService][web] HTTP status: ${response.statusCode}');
      print('[DetectionService][web] RAW body: ${response.body}');

      if (response.statusCode == 200) {
        final decoded = jsonDecode(response.body);
        final Map<String, dynamic> json =
            decoded is String ? jsonDecode(decoded) : decoded as Map<String, dynamic>;
        print('[DetectionService][web] Decoded keys: ${json.keys.toList()}');
        return DetectionResult.fromJson(json);
      }
      print('[DetectionService][web] Non-200: ${response.statusCode}');
      return null;
    } catch (e) {
      print('[DetectionService][web] Error: $e');
      return null;
    }
  }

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

      print('[DetectionService] HTTP status: ${response.statusCode}');
      print('[DetectionService] RAW body: ${response.body}');

      if (response.statusCode == 200) {
        final decoded = jsonDecode(response.body);
        // Spring Boot may return the AI result as a raw JSON string (double-encoded)
        final Map<String, dynamic> json =
            decoded is String ? jsonDecode(decoded) : decoded as Map<String, dynamic>;
        print('[DetectionService] Decoded keys: ${json.keys.toList()}');
        return DetectionResult.fromJson(json);
      } else if (response.statusCode == 401) {
        throw Exception('Unauthorized');
      }
      print('[DetectionService] Non-200 status: ${response.statusCode} body: ${response.body}');
      return null;
    } catch (e) {
      print('[DetectionService] Detection error: $e');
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
