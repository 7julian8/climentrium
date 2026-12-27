package com.climentrium.remote;
import android.app.Activity;
import android.os.Bundle;
import android.view.View;
import android.webkit.*;
import android.widget.*;
public class MainActivity extends Activity {
  public void onCreate(Bundle b) {
    super.onCreate(b);
    LinearLayout box = new LinearLayout(this);
    box.setOrientation(LinearLayout.VERTICAL);
    box.setFitsSystemWindows(true);
    final EditText url = new EditText(this);
    url.setHint("Address from your PC, e.g. http://192.168.1.20:8723");
    url.setSingleLine();
    url.setText(getPreferences(0).getString("url", ""));
    Button go = new Button(this);
    go.setText("Open");
    final WebView web = new WebView(this);
    web.getSettings().setJavaScriptEnabled(true);
    web.getSettings().setDomStorageEnabled(true);
    web.setWebViewClient(new WebViewClient());
    go.setOnClickListener(new View.OnClickListener() {
      public void onClick(View v) {
        String u = url.getText().toString().trim();
        if (!u.startsWith("http")) u = "http://" + u;
        getPreferences(0).edit().putString("url", u).apply();
        web.loadUrl(u);
      }
    });
    box.addView(url);
    box.addView(go);
    box.addView(web, new LinearLayout.LayoutParams(-1, 0, 1));
    setContentView(box);
    if (url.length() > 0) go.performClick();
  }
}
