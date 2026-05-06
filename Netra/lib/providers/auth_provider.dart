import 'package:flutter/material.dart';
import '../services/auth_service.dart';

class AuthProvider extends ChangeNotifier {
  final AuthService _authService = AuthService();
  bool _isLoading = true;
  bool _isAuthenticated = false;

  bool get isLoading => _isLoading;
  bool get isAuthenticated => _isAuthenticated;

  Future<void> init() async {
    _isLoading = true;
    notifyListeners();

    _isAuthenticated = await _authService.isAuthenticated();
    if (_isAuthenticated) {
      // Validate token
      final valid = await _authService.verifyHealth();
      if (!valid) {
        _isAuthenticated = await _authService.registerDevice();
      }
    } else {
      _isAuthenticated = await _authService.registerDevice();
    }

    _isLoading = false;
    notifyListeners();
  }
}
