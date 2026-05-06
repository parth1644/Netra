import 'dart:collection';
import 'package:flutter_tts/flutter_tts.dart';

class TtsService {
  final FlutterTts _flutterTts = FlutterTts();
  final Queue<String> _alertQueue = Queue<String>();
  bool _isSpeaking = false;

  Future<void> init() async {
    await _flutterTts.setLanguage("en-US");
    await _flutterTts.setSpeechRate(0.5); // Default
    await _flutterTts.setVolume(0.8);

    _flutterTts.setCompletionHandler(() {
      _isSpeaking = false;
      _speakNext();
    });
  }

  Future<void> updateSettings({required int speechRate, required int volume}) async {
    // speechRate: 50-300 to 0.0-1.0 roughly
    double rate = (speechRate - 50) / 250.0;
    if (rate < 0.1) rate = 0.1;
    if (rate > 1.0) rate = 1.0;
    
    // volume: 0-100 to 0.0-1.0
    double vol = volume / 100.0;
    if (vol < 0.0) vol = 0.0;
    if (vol > 1.0) vol = 1.0;

    await _flutterTts.setSpeechRate(rate);
    await _flutterTts.setVolume(vol);
  }

  void speakAlert(String text) {
    if (text.isEmpty) return;
    
    // Don't queue more than 2 alerts
    if (_alertQueue.length >= 2) {
      _alertQueue.removeFirst(); // Drop the oldest
    }
    
    _alertQueue.addLast(text);
    _speakNext();
  }

  Future<void> _speakNext() async {
    if (_isSpeaking || _alertQueue.isEmpty) return;
    
    _isSpeaking = true;
    final text = _alertQueue.removeFirst();
    await _flutterTts.speak(text);
  }

  void stop() {
    _alertQueue.clear();
    _flutterTts.stop();
    _isSpeaking = false;
  }
}
