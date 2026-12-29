package my.cdplayer;
import android.app.Activity;
import android.content.*;
import android.content.res.Configuration;
import android.graphics.drawable.GradientDrawable;
import android.media.AudioManager;
import android.net.Uri;
import android.os.*;
import android.view.*;
import android.widget.*;

public class MainActivity extends Activity {
    final Handler h = new Handler();
    TextView title, time;
    SeekBar bar;
    ListView list;
    Button playBtn, loopBtn;
    Uri pending;
    boolean dragging;
    final Runnable tick = new Runnable() {
        public void run() { refresh(); h.postDelayed(this, 300); }
    };

    public void onCreate(Bundle b) {
        super.onCreate(b);
        setVolumeControlStream(AudioManager.STREAM_MUSIC);
        startService(new Intent(this, PlayerService.class));
        pending = getIntent().getData();
        build();
    }
    protected void onNewIntent(Intent i) { pending = i.getData(); }
    protected void onResume() { super.onResume(); h.post(tick); }
    protected void onPause() { super.onPause(); h.removeCallbacks(tick); }
    public void onConfigurationChanged(Configuration c) { super.onConfigurationChanged(c); build(); }

    GradientDrawable grad(int top, int bottom) {
        GradientDrawable g = new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM, new int[]{top, bottom});
        g.setCornerRadius(8);
        g.setStroke(1, 0xff0d5f80);
        return g;
    }
    android.graphics.drawable.Drawable paper() {
        android.graphics.Bitmap t = android.graphics.Bitmap.createBitmap(64, 64, android.graphics.Bitmap.Config.ARGB_8888);
        t.eraseColor(0xfff6f6f4);
        java.util.Random r = new java.util.Random(7);
        for (int i = 0; i < 260; i++) t.setPixel(r.nextInt(64), r.nextInt(64), 0xffdcdcd8);
        android.graphics.drawable.BitmapDrawable d = new android.graphics.drawable.BitmapDrawable(getResources(), t);
        d.setTileModeXY(android.graphics.Shader.TileMode.REPEAT, android.graphics.Shader.TileMode.REPEAT);
        return d;
    }
    TextView header() {
        TextView t = new TextView(this);
        t.setText("\u2726 CD PLAYER \u2726");
        t.setTextSize(22);
        t.setTypeface(android.graphics.Typeface.SERIF, android.graphics.Typeface.BOLD_ITALIC);
        t.setTextColor(0xffffd86b);
        t.setShadowLayer(8, 0, 0, 0xff00d5ff);
        t.setGravity(Gravity.CENTER);
        t.setPadding(0, 6, 0, 6);
        t.setBackgroundDrawable(new GradientDrawable(GradientDrawable.Orientation.LEFT_RIGHT,
                new int[]{0xff000000, 0xff0b4fb0, 0xff000000}));
        return t;
    }
    Button button(LinearLayout row, String label, final int action) {
        Button b = new Button(this);
        b.setText(label);
        b.setTextColor(0xffffffff);
        b.setBackgroundDrawable(grad(0xff3cbbe3, 0xff11749b));
        b.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { act(action); }
        });
        row.addView(b, new LinearLayout.LayoutParams(0, -2, 1));
        return b;
    }
    void act(int a) {
        PlayerService s = PlayerService.me;
        if (s == null) return;
        if (a == 0) s.prev();
        else if (a == 1) s.skip(-10000);
        else if (a == 2) s.toggle();
        else if (a == 3) s.skip(10000);
        else if (a == 4) s.next();
        else s.loop = (s.loop + 1) % 3;
        refresh();
    }
    void build() {
        boolean wide = getResources().getConfiguration().orientation == Configuration.ORIENTATION_LANDSCAPE;
        LinearLayout root = new LinearLayout(this), left = new LinearLayout(this), row = new LinearLayout(this);
        root.setOrientation(wide ? 0 : 1);
        root.setBackgroundDrawable(paper());
        left.setOrientation(1);
        title = new TextView(this);
        title.setTextColor(0xff12769c);
        title.setSingleLine();
        title.setGravity(Gravity.CENTER);
        time = new TextView(this);
        time.setTextColor(0xff555555);
        time.setGravity(Gravity.CENTER);
        bar = new SeekBar(this);
        bar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            public void onProgressChanged(SeekBar s, int p, boolean user) { }
            public void onStartTrackingTouch(SeekBar s) { dragging = true; }
            public void onStopTrackingTouch(SeekBar s) {
                dragging = false;
                if (PlayerService.me != null && PlayerService.me.ready) PlayerService.me.mp.seekTo(s.getProgress());
            }
        });
        if (!wide) left.addView(header());
        left.addView(new CdView(this), new LinearLayout.LayoutParams(-1, 0, 1));
        left.addView(title);
        left.addView(bar, new LinearLayout.LayoutParams(-1, -2));
        left.addView(time);
        button(row, "|<", 0);
        button(row, "-10", 1);
        playBtn = button(row, "PLAY", 2);
        button(row, "+10", 3);
        button(row, ">|", 4);
        left.addView(row);
        LinearLayout row2 = new LinearLayout(this);
        loopBtn = button(row2, "LOOP", 5);
        left.addView(row2);
        list = new ListView(this);
        list.setCacheColorHint(0);
        list.setOnItemClickListener(new AdapterView.OnItemClickListener() {
            public void onItemClick(AdapterView<?> a, View v, int i, long id) { PlayerService.me.play(i); }
        });
        root.addView(left, new LinearLayout.LayoutParams(wide ? 0 : -1, wide ? -1 : 0, 3));
        LinearLayout side = new LinearLayout(this);
        side.setOrientation(1);
        if (wide) side.addView(header());
        side.addView(list, new LinearLayout.LayoutParams(-1, -1));
        root.addView(side, new LinearLayout.LayoutParams(wide ? 0 : -1, wide ? -1 : 0, 2));
        setContentView(root);
    }
    String clock(int ms) { return String.format("%d:%02d", ms / 60000, ms / 1000 % 60); }
    void refresh() {
        PlayerService s = PlayerService.me;
        if (s == null) return;
        if (list.getAdapter() == null)
            list.setAdapter(new ArrayAdapter<String>(this, android.R.layout.simple_list_item_1, s.titles) {
                public View getView(int i, View old, ViewGroup parent) {
                    TextView v = (TextView) super.getView(i, old, parent);
                    v.setTextColor(0xff12769c);
                    v.setTextSize(15);
                    return v;
                }
            });
        if (pending != null) {
            s.open(pending);
            pending = null;
            ((BaseAdapter) list.getAdapter()).notifyDataSetChanged();
        }
        title.setText(s.index < 0 ? (s.titles.isEmpty() ? "No music found" : "Pick a song") : s.titles.get(s.index));
        int pos = s.ready ? s.mp.getCurrentPosition() : 0, len = s.ready ? s.mp.getDuration() : 0;
        bar.setMax(len);
        if (!dragging) bar.setProgress(pos);
        time.setText(clock(pos) + " / " + clock(len));
        playBtn.setText(s.playing() ? "PAUSE" : "PLAY");
        loopBtn.setText(new String[]{"LOOP: OFF", "LOOP: ALL", "LOOP: ONE"}[s.loop]);
    }
    // Xperia Play: L/R = previous/next, d-pad left/right = seek, square = play, triangle = loop
    public boolean dispatchKeyEvent(KeyEvent e) {
        int k = e.getKeyCode(), a = -1;
        if (k == KeyEvent.KEYCODE_BUTTON_L1 || k == KeyEvent.KEYCODE_MEDIA_PREVIOUS) a = 0;
        else if (k == KeyEvent.KEYCODE_DPAD_LEFT) a = 1;
        else if (k == KeyEvent.KEYCODE_BUTTON_X || k == KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE || k == KeyEvent.KEYCODE_HEADSETHOOK) a = 2;
        else if (k == KeyEvent.KEYCODE_DPAD_RIGHT) a = 3;
        else if (k == KeyEvent.KEYCODE_BUTTON_R1 || k == KeyEvent.KEYCODE_MEDIA_NEXT) a = 4;
        else if (k == KeyEvent.KEYCODE_BUTTON_Y) a = 5;
        if (a < 0) return super.dispatchKeyEvent(e);
        if (e.getAction() == KeyEvent.ACTION_DOWN) act(a);
        return true;
    }
}
