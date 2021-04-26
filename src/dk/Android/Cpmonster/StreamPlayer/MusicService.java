package dk.Android.Cpmonster.StreamPlayer;

/* Class MusicService.java 
 * by Christian Münster
 */

import java.io.IOException;

import android.app.Notification;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Context;
import android.content.Intent;
import android.media.AudioManager;
import android.media.MediaPlayer;
import android.media.MediaPlayer.OnBufferingUpdateListener;
import android.media.MediaPlayer.OnCompletionListener;
import android.media.MediaPlayer.OnErrorListener;
import android.media.MediaPlayer.OnPreparedListener;
import android.media.MediaPlayer.OnVideoSizeChangedListener;
import android.net.wifi.WifiManager;
import android.net.wifi.WifiManager.WifiLock;
import android.os.IBinder;
import android.os.PowerManager;

import com.spoledge.aacdecoder.AACPlayer;
import com.spoledge.aacdecoder.PlayerCallback;
//import android.util.Log;

public class MusicService extends Service implements OnCompletionListener,
		OnPreparedListener, OnErrorListener, OnBufferingUpdateListener, OnVideoSizeChangedListener, PlayerCallback {

	// The tag we put on debug messages
	final static String TAG = "24SevenPlayer";

	public static final String ACTION_PLAY = "dk.Android.Cpmonster.StreamPlayer.action.PLAY";
	public static final String ACTION_STOP = "dk.Android.Cpmonster.StreamPlayer.action.STOP";
	public static final String ACTION_URL = "dk.Android.Cpmonster.StreamPlayer.action.URL";
	
	// our media player
	public static MediaPlayer mPlayer = null;
	public static AACPlayer aacPlayer = null;

	enum State {
		Retrieving, // the MediaRetriever is retrieving music
		Stopped, // media player is stopped and not prepared to play
		Preparing, // media player is preparing...
		Playing, Paused // play back paused (media player ready!)
	};

	public static State PlayerState() {
		return mState;
	}

	static State mState = State.Stopped;	
	WifiLock mWifiLock;
	final int NOTIFICATION_ID = 1;
	NotificationManager mNotificationManager;

	Notification mNotification = null;

	void createMediaPlayerIfNeeded() {
		if (App.UseLowStream()) {
			aacPlayer = new AACPlayer();			
			aacPlayer.setPlayerCallback(this);
			
		}
		else {
			mPlayer = new MediaPlayer();
			mPlayer.setWakeMode(getApplicationContext(), PowerManager.PARTIAL_WAKE_LOCK);

			mPlayer.setOnPreparedListener(this);
			mPlayer.setOnCompletionListener(this);
			mPlayer.setOnErrorListener(this);	
			mPlayer.setOnBufferingUpdateListener(this);			
		}
	}

	@Override
	public void onCreate() {
		mWifiLock = ((WifiManager) getSystemService(Context.WIFI_SERVICE)).createWifiLock(WifiManager.WIFI_MODE_FULL, "mylock");
		mNotificationManager = (NotificationManager) getSystemService(NOTIFICATION_SERVICE);
	}
	
	@Override
	public int onStartCommand(Intent intent, int flags, int startId) {
		String action = intent.getAction();		
		if (action.equals(ACTION_STOP)) {
			mState = State.Stopped;
			relaxResources(true);
			stopSelf();
		}
		else if (action.equals(ACTION_URL) && (mState == State.Playing || mState == State.Paused || mState == State.Stopped)) {			
				playNextSong();
			}
		return START_NOT_STICKY;
	}
	
	void relaxResources(boolean releaseMediaPlayer) {
		// stop being a foreground service
		stopForeground(true);

		// stop and release the Media Player, if it's available
		if (releaseMediaPlayer && mPlayer != null) {
			mPlayer.reset();
			mPlayer.release();
			mPlayer = null;
		}		
		
		if (releaseMediaPlayer && aacPlayer != null)
		{
			aacPlayer.stop();
			aacPlayer = null;
		}

		// we can also release the Wifi lock, if we're holding it
		if (mWifiLock.isHeld())
			mWifiLock.release();
	}

	void playNextSong() {		
		mState = State.Playing;
		relaxResources(true); // release everything except MediaPlayer		
		try {
			createMediaPlayerIfNeeded();

			if (App.UseLowStream()) {				
				aacPlayer.playAsync(App.StreamUrl);
			}
			else {
				mPlayer.setAudioStreamType(AudioManager.STREAM_MUSIC);
				mPlayer.setDataSource(App.StreamUrl);
				mPlayer.prepareAsync();				
			}
			mState = State.Preparing;					
			setUpAsForeground(App.StreamUrl);			
			mWifiLock.acquire();
		} 
		catch (IOException ex) {
			ex.printStackTrace();
		}
	}

	/** Called when media player is done playing current song. */
	public void onCompletion(MediaPlayer player) {
		// The media player finished playing the current song, so we go ahead
		// and start the next.
		playNextSong();		
	}

	/** Called when media player is done preparing. */
	public void onPrepared(MediaPlayer player) {
		mState = State.Playing;		
		if (!mPlayer.isPlaying()) mPlayer.start();
	}

	void setUpAsForeground(String text) {
		PendingIntent pi = PendingIntent.getActivity(getApplicationContext(), 0, new Intent(getApplicationContext(), MainActivity.class), PendingIntent.FLAG_UPDATE_CURRENT);
		
		mNotification = new Notification();
		mNotification.tickerText = text;
		mNotification.icon = R.drawable.ic_stat_playing;
		mNotification.flags |= Notification.FLAG_ONGOING_EVENT;
		mNotification.setLatestEventInfo(getApplicationContext(), "24/Seven Player", text, pi);
		startForeground(NOTIFICATION_ID, mNotification);
	}

	public boolean onError(MediaPlayer mp, int what, int extra) {
		relaxResources(true);
		if (mState == State.Playing)
			playNextSong();
		return true; // true indicates we handled the error
	}
	
	@Override
	public void onDestroy() {
		// Service is being killed, so make sure we release our resources
		mState = State.Stopped;
		relaxResources(true);		
	}

	@Override
	public IBinder onBind(Intent arg0) {
		return null;
	}

	public void onBufferingUpdate(MediaPlayer arg0, int arg1) {	}

	public void onVideoSizeChanged(MediaPlayer arg0, int arg1, int arg2) { }

	public void playerException(Throwable arg0) {
		relaxResources(true);
		if (mState == State.Playing)
			playNextSong();		
	}

	public void playerMetadata(String arg0, String arg1) {	}

	public void playerPCMFeedBuffer(boolean arg0, int arg1, int arg2) {	}

	public void playerStarted() {
		mState = State.Playing;
	}

	public void playerStopped(int arg0) {
		if (mState == State.Playing)
			playNextSong();
	}
	
	public static interface OnPlayerStoppedListener {
        public void playerStopped();
    }	
	public static OnPlayerStoppedListener onPlayerStopped;
	
	public static void setPlayerStoppedListener(OnPlayerStoppedListener l){
		onPlayerStopped = l;
	}
}
