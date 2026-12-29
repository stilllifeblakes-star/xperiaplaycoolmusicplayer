package my.cdplayer;
import android.app.*;
import android.content.*;
import android.database.Cursor;
import android.media.*;
import android.net.Uri;
import android.os.*;
import android.provider.MediaStore;
import android.widget.Toast;
import java.util.ArrayList;

public class PlayerService extends Service implements MediaPlayer.OnCompletionListener,
        MediaPlayer.OnErrorListener, AudioManager.OnAudioFocusChangeListener {
    static PlayerService me;
    final ArrayList<String> titles = new ArrayList<String>(), uris = new ArrayList<String>();
    final MediaPlayer mp = new MediaPlayer();
    int index = -1, loop = 1; // 0 off, 1 all, 2 one
    boolean ready;
    final BroadcastReceiver unplug = new BroadcastReceiver() {
        public void onReceive(Context c, Intent i) { pause(); }
    };

    public void onCreate() {
        mp.setWakeMode(this, PowerManager.PARTIAL_WAKE_LOCK);
        mp.setAudioStreamType(AudioManager.STREAM_MUSIC);
        mp.setOnCompletionListener(this);
        mp.setOnErrorListener(this);
        registerReceiver(unplug, new IntentFilter(AudioManager.ACTION_AUDIO_BECOMING_NOISY));
        Cursor c = getContentResolver().query(MediaStore.Audio.Media.EXTERNAL_CONTENT_URI,
                new String[]{"_id", "title", "artist"}, "is_music != 0", null, "title");
        if (c != null) {
            while (c.moveToNext()) {
                uris.add(Uri.withAppendedPath(MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, c.getString(0)).toString());
                titles.add(c.getString(1) + " - " + c.getString(2));
            }
            c.close();
        }
        me = this;
    }
    void play(int i) {
        if (uris.isEmpty()) return;
        index = (i + uris.size()) % uris.size();
        ready = false;
        try {
            mp.reset();
            mp.setDataSource(this, Uri.parse(uris.get(index)));
            mp.prepare();
            ready = true;
            start();
            notice();
        } catch (Exception e) {
            Toast.makeText(this, "Can't play that file", Toast.LENGTH_SHORT).show();
        }
    }
    void open(Uri u) {
        uris.add(u.toString());
        titles.add(String.valueOf(u.getLastPathSegment()));
        play(uris.size() - 1);
    }
    void start() {
        ((AudioManager) getSystemService(AUDIO_SERVICE)).requestAudioFocus(this,
                AudioManager.STREAM_MUSIC, AudioManager.AUDIOFOCUS_GAIN);
        mp.start();
    }
    void pause() { if (playing()) mp.pause(); }
    boolean playing() { return ready && mp.isPlaying(); }
    void toggle() {
        if (!ready) play(Math.max(index, 0));
        else if (playing()) pause();
        else start();
    }
    void next() { play(index + 1); }
    void prev() {
        if (ready && mp.getCurrentPosition() > 3000) mp.seekTo(0);
        else play(index - 1);
    }
    void skip(int ms) {
        if (ready) mp.seekTo(Math.max(0, Math.min(mp.getDuration(), mp.getCurrentPosition() + ms)));
    }
    public void onCompletion(MediaPlayer m) {
        if (loop == 2) play(index);
        else if (loop == 1 || index < uris.size() - 1) next();
    }
    public boolean onError(MediaPlayer m, int what, int extra) { ready = false; return true; }
    public void onAudioFocusChange(int change) { if (change < 0) pause(); }

    // Ongoing notification so Android 2.3 keeps the music alive in the background
    void notice() {
        try {
            Notification n = new Notification(android.R.drawable.ic_media_play, null, 0);
            PendingIntent p = PendingIntent.getActivity(this, 0, new Intent(this, MainActivity.class), 0);
            Notification.class.getMethod("setLatestEventInfo", Context.class, CharSequence.class,
                    CharSequence.class, PendingIntent.class).invoke(n, this, "CD Player", titles.get(index), p);
            startForeground(1, n);
        } catch (Exception ignored) { }
    }
    public void onDestroy() { unregisterReceiver(unplug); mp.release(); me = null; }
    public IBinder onBind(Intent i) { return null; }
}
