import 'package:flutter/material.dart';
import 'package:shared_preferences/shared_preferences.dart';
import '../config/api_config.dart';
import '../models/user_settings.dart';
import '../services/settings_service.dart';
import '../services/tts_service.dart';

class SettingsProvider extends ChangeNotifier {
  final SettingsService _settingsService = SettingsService();
  final TtsService _ttsService = TtsService();

  UserSettings? _settings;
  UserSettings? get settings => _settings;
  TtsService get ttsService => _ttsService;

  Future<void> init() async {
    final prefs = await SharedPreferences.getInstance();
    final url = prefs.getString('base_url');
    if (url != null) {
      ApiConfig.baseUrl = url;
    }

    await _ttsService.init();
    
    _settings = await _settingsService.getSettings();
    _settings ??= UserSettings(speechRate: 150, volume: 80, vibration: true);
    
    await _ttsService.updateSettings(
        speechRate: _settings!.speechRate, volume: _settings!.volume);
    
    notifyListeners();
  }

  Future<void> updateSettings(UserSettings newSettings) async {
    _settings = newSettings;
    notifyListeners();

    await _ttsService.updateSettings(
        speechRate: _settings!.speechRate, volume: _settings!.volume);

    await _settingsService.updateSettings(newSettings);
  }

  Future<void> updateBaseUrl(String url) async {
    ApiConfig.baseUrl = url;
    final prefs = await SharedPreferences.getInstance();
    await prefs.setString('base_url', url);
    notifyListeners();
  }
}
