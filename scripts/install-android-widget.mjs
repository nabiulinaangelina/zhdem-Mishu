import fs from 'node:fs';
import path from 'node:path';

const root = process.cwd();
const androidRoot = path.join(root, 'android');
const appId = JSON.parse(fs.readFileSync(path.join(root, 'capacitor.config.json'), 'utf8')).appId;
const app = path.join(androidRoot, 'app', 'src', 'main');
const javaDir = path.join(app, 'java', ...appId.split('.'));

if (!fs.existsSync(path.join(app, 'AndroidManifest.xml'))) {
  throw new Error('Android-проект ещё не создан. Сначала выполните npx cap add android.');
}

fs.mkdirSync(javaDir, { recursive: true });
for (const file of ['CountdownWidgetPlugin.java', 'CountdownWidgetProvider.java']) {
  fs.copyFileSync(path.join(root, 'android-widget', file), path.join(javaDir, file));
}

const resources = [
  ['countdown_widget.xml', 'res/layout/countdown_widget.xml'],
  ['widget_background.xml', 'res/drawable/widget_background.xml'],
  ['countdown_widget_info.xml', 'res/xml/countdown_widget_info.xml'],
  ['widget_strings.xml', 'res/values/widget_strings.xml'],
];
for (const [source, target] of resources) {
  const destination = path.join(app, target);
  fs.mkdirSync(path.dirname(destination), { recursive: true });
  fs.copyFileSync(path.join(root, 'android-widget', source), destination);
}

const mainActivity = `package ${appId};

import android.os.Bundle;
import com.getcapacitor.BridgeActivity;

public class MainActivity extends BridgeActivity {
    @Override
    public void onCreate(Bundle savedInstanceState) {
        registerPlugin(CountdownWidgetPlugin.class);
        super.onCreate(savedInstanceState);
    }
}
`;
fs.writeFileSync(path.join(javaDir, 'MainActivity.java'), mainActivity);

const manifestPath = path.join(app, 'AndroidManifest.xml');
let manifest = fs.readFileSync(manifestPath, 'utf8');
const permissions = [
  'android.permission.RECORD_AUDIO',
  'android.permission.MODIFY_AUDIO_SETTINGS',
];
const missingPermissions = permissions
  .filter((permission) => !manifest.includes(`android:name="${permission}"`))
  .map((permission) => `    <uses-permission android:name="${permission}" />`);
if (missingPermissions.length) {
  const applicationIndex = manifest.indexOf('<application');
  if (applicationIndex < 0) throw new Error('В AndroidManifest.xml не найден тег application.');
  manifest = manifest.slice(0, applicationIndex) + missingPermissions.join('\n') + '\n' + manifest.slice(applicationIndex);
}

if (!manifest.includes('CountdownWidgetProvider')) {
  const receiver = `        <receiver
            android:name="${appId}.CountdownWidgetProvider"
            android:exported="true"
            android:label="@string/widget_label">
            <intent-filter>
                <action android:name="android.appwidget.action.APPWIDGET_UPDATE" />
            </intent-filter>
            <meta-data
                android:name="android.appwidget.provider"
                android:resource="@xml/countdown_widget_info" />
        </receiver>
`;
  if (!manifest.includes('</application>')) throw new Error('В AndroidManifest.xml не найден закрывающий тег application.');
  manifest = manifest.replace('</application>', `${receiver}    </application>`);
}
fs.writeFileSync(manifestPath, manifest);
console.log('Подключён Android-виджет и разрешение на запись аудиооткрыток.');
