import 'package:flutter/material.dart';
import 'package:provider/provider.dart';
import '../providers/settings_provider.dart';

import '../config/api_config.dart';

class SettingsScreen extends StatefulWidget {
  const SettingsScreen({super.key});

  @override
  State<SettingsScreen> createState() => _SettingsScreenState();
}

class _SettingsScreenState extends State<SettingsScreen> {
  late TextEditingController _urlController;

  @override
  void initState() {
    super.initState();
    _urlController = TextEditingController(text: ApiConfig.baseUrl);
  }

  @override
  void dispose() {
    _urlController.dispose();
    super.dispose();
  }

  @override
  Widget build(BuildContext context) {
    final settingsProvider = context.watch<SettingsProvider>();
    final settings = settingsProvider.settings;

    if (settings == null) {
      return const Scaffold(
          body: Center(child: CircularProgressIndicator()));
    }

    return Scaffold(
      appBar: AppBar(
        title: const Text('Settings', style: TextStyle(fontSize: 24)),
      ),
      body: ListView(
        padding: const EdgeInsets.all(16.0),
        children: [
          const Text('Speech Speed',
              style: TextStyle(fontSize: 22, fontWeight: FontWeight.bold)),
          Semantics(
            label: 'Speech Speed Slider',
            value: '${settings.speechRate}',
            child: Slider(
              value: settings.speechRate.toDouble(),
              min: 50,
              max: 300,
              divisions: 25,
              label: settings.speechRate.toString(),
              onChanged: (val) {
                settingsProvider.updateSettings(
                    settings.copyWith(speechRate: val.toInt()));
              },
            ),
          ),
          const SizedBox(height: 24),

          const Text('Volume',
              style: TextStyle(fontSize: 22, fontWeight: FontWeight.bold)),
          Semantics(
            label: 'Volume Slider',
            value: '${settings.volume}',
            child: Slider(
              value: settings.volume.toDouble(),
              min: 0,
              max: 100,
              divisions: 10,
              label: settings.volume.toString(),
              onChanged: (val) {
                settingsProvider.updateSettings(
                    settings.copyWith(volume: val.toInt()));
              },
            ),
          ),
          const SizedBox(height: 24),

          Semantics(
            label: 'Vibration Toggle',
            child: SwitchListTile(
              title: const Text('Vibration',
                  style:
                      TextStyle(fontSize: 22, fontWeight: FontWeight.bold)),
              value: settings.vibration,
              onChanged: (val) {
                settingsProvider
                    .updateSettings(settings.copyWith(vibration: val));
              },
            ),
          ),
          const SizedBox(height: 24),

          const Text('Backend URL',
              style: TextStyle(fontSize: 22, fontWeight: FontWeight.bold)),
          const SizedBox(height: 8),
          Semantics(
            label: 'Backend URL text input',
            child: TextField(
              controller: _urlController,
              decoration: const InputDecoration(
                border: OutlineInputBorder(),
                hintText: 'http://192.168.1.x:8080',
              ),
              style: const TextStyle(fontSize: 20),
            ),
          ),
          const SizedBox(height: 16),

          ElevatedButton(
            onPressed: () {
              FocusScope.of(context).unfocus();
              settingsProvider.updateBaseUrl(_urlController.text);
              ScaffoldMessenger.of(context).showSnackBar(
                const SnackBar(
                  content: Text('URL Saved',
                      style: TextStyle(fontSize: 18)),
                ),
              );
            },
            child: const Text('Save URL',
                style: TextStyle(fontSize: 20)),
          ),
        ],
      ),
    );
  }
}