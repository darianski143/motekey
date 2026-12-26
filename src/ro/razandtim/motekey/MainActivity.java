package ro.razandtim.motekey;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.ActivityNotFoundException;
import android.content.ComponentName;
import android.content.DialogInterface;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.os.Bundle;
import android.provider.Settings;
import android.view.View;
import android.view.ViewGroup;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.TextView;
import android.widget.Toast;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

public class MainActivity extends Activity {
    private ArrayAdapter<String> rows;
    private TextView remote;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        int pad = (int) (48 * getResources().getDisplayMetrics().density);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(pad, pad / 2, pad, pad / 2);

        TextView title = new TextView(this);
        title.setText("motekey");
        title.setTextSize(30);
        root.addView(title);

        TextView hint = new TextView(this);
        hint.setText("Select a remote button, then choose the app it should open.");
        hint.setTextSize(16);
        hint.setPadding(0, 0, 0, pad / 4);
        root.addView(hint);

        remote = new TextView(this);
        remote.setTextSize(16);
        remote.setPadding(0, 0, 0, pad / 4);
        root.addView(remote);

        rows = new ArrayAdapter<String>(this, android.R.layout.simple_list_item_1);
        ListView list = new ListView(this);
        list.setAdapter(rows);
        list.setOnItemClickListener(new AdapterView.OnItemClickListener() {
            @Override public void onItemClick(AdapterView<?> p, View v, int pos, long id) {
                if (pos < Buttons.CODES.length) chooseApp(pos);
                else if (pos == Buttons.CODES.length) openAccessibility();
                else new Updater(MainActivity.this).check();
            }
        });
        root.addView(list, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));
        setContentView(root);
        list.requestFocus();
    }

    @Override
    protected void onResume() {
        super.onResume();
        refresh();
    }

    private void refresh() {
        Remote r = Remote.find();
        remote.setVisibility(r == null ? View.GONE : View.VISIBLE);
        if (r != null) remote.setText("Remote: " + r.name + (r.name.contains(r.model) ? "" : " (" + r.model + ")"));
        List<String> items = new ArrayList<String>();
        for (int i = 0; i < Buttons.CODES.length; i++) {
            items.add(Buttons.NAMES[i] + "   \u2192   " + label(Buttons.target(this, Buttons.CODES[i])));
        }
        items.add(!serviceOn() ? "Service: OFF - select to open Accessibility settings"
                : KeyService.running ? "Service: running" : "Service: enabled, but the TV has not started it");
        items.add("Check for updates (installed: " + Updater.installedVersion(this) + ")");
        rows.clear();
        rows.addAll(items);
    }

    private String label(String pkg) {
        if (pkg == null) return "TV default";
        try {
            PackageManager pm = getPackageManager();
            return pm.getApplicationLabel(pm.getApplicationInfo(pkg, 0)).toString();
        } catch (PackageManager.NameNotFoundException e) {
            return "not installed (" + pkg + ")";
        }
    }

    private boolean serviceOn() {
        String on = Settings.Secure.getString(getContentResolver(), Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES);
        if (on == null) return false;
        ComponentName me = new ComponentName(this, KeyService.class);
        for (String s : on.split(":")) if (me.equals(ComponentName.unflattenFromString(s))) return true;
        return false;
    }

    private void openAccessibility() {
        try {
            startActivity(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS));
        } catch (ActivityNotFoundException e) {
            Toast.makeText(this, "Open Settings > System > Accessibility", Toast.LENGTH_LONG).show();
        }
    }

    private void chooseApp(final int pos) {
        PackageManager pm = getPackageManager();
        Map<String, String> found = new TreeMap<String, String>(); // package -> label
        for (String cat : new String[]{Intent.CATEGORY_LEANBACK_LAUNCHER, Intent.CATEGORY_LAUNCHER}) {
            for (ResolveInfo r : pm.queryIntentActivities(new Intent(Intent.ACTION_MAIN).addCategory(cat), 0)) {
                String pkg = r.activityInfo.packageName;
                if (!found.containsKey(pkg)) found.put(pkg, r.activityInfo.applicationInfo.loadLabel(pm).toString());
            }
        }
        final List<Map.Entry<String, String>> apps = new ArrayList<Map.Entry<String, String>>(found.entrySet());
        Collections.sort(apps, new Comparator<Map.Entry<String, String>>() {
            @Override public int compare(Map.Entry<String, String> a, Map.Entry<String, String> b) {
                return a.getValue().compareToIgnoreCase(b.getValue());
            }
        });
        String[] names = new String[apps.size() + 1];
        names[0] = "TV default (no change)";
        for (int i = 0; i < apps.size(); i++) names[i + 1] = apps.get(i).getValue();

        new AlertDialog.Builder(this)
            .setTitle(Buttons.NAMES[pos] + " button opens:")
            .setItems(names, new DialogInterface.OnClickListener() {
                @Override public void onClick(DialogInterface d, int which) {
                    String pkg = which == 0 ? null : apps.get(which - 1).getKey();
                    Buttons.setTarget(MainActivity.this, Buttons.CODES[pos], pkg);
                    android.util.Log.i("motekey", "Set button " + Buttons.CODES[pos] + " to " + pkg);
                    refresh();
                }
            })
            .show();
    }
}
