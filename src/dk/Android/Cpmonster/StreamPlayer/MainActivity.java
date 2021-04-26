package dk.Android.Cpmonster.StreamPlayer;

import java.util.Date;

import android.app.Activity;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.BitmapFactory;
import android.graphics.drawable.BitmapDrawable;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.preference.PreferenceManager;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.Menu;
import android.view.MenuInflater;
import android.view.MenuItem;
import android.view.View;
import android.view.View.OnClickListener;
import android.view.ViewGroup.LayoutParams;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.PopupWindow;
import android.widget.TextView;
import android.widget.Toast;

import com.google.ads.AdRequest;

import dk.Android.Cpmonster.StreamPlayer.MusicService.State;
import dk.Android.Cpmonster.StreamPlayer.MusicStopReceiver.StopPlayerListener;

public class MainActivity extends Activity implements OnClickListener, MusicService.OnPlayerStoppedListener, StopPlayerListener  {

	ImageView albumArtView;
	public ImageView queueArtView1;
	ImageView queueArtView2;
	ImageView queueArtView3;
	ImageView queueArtView4;
	ImageView queueArtView5;
	LinearLayout queueHolder;
	View buttonHolder;
	TextView albumTitle;
	TextView composerTitle;
	TextView trackTitle;

	ImageView imgButton1;
	ImageView imgButton2;
	ImageView imgButton3;
	ImageView imgButton4;
	ImageView imgButton5;

	LinearLayout albumHolder;
	LinearLayout background;
	LinearLayout trackInfoBox;
	
	com.google.ads.AdView add;
	
	private Handler mHandler = new Handler();	
	
	Date timeStamp = new Date();
	Date firstBackClick = new Date();
	public SharedPreferences prefs;
	protected boolean clearInterface = false;

	@Override
	public void onCreate(Bundle savedInstanceState) {
		super.onCreate(savedInstanceState);
		setContentView(R.layout.main);
		
		trackInfoBox = (LinearLayout) findViewById(R.id.llTrackInfoBox);

		albumTitle = (TextView) findViewById(R.id.albumTitle);
		trackTitle = (TextView) findViewById(R.id.TrackTitle);
		composerTitle = (TextView) findViewById(R.id.ComposerTitle);
		background = (LinearLayout) findViewById(R.id.llBackground);

		imgButton1 = (ImageView) findViewById(R.id.button1);
		imgButton2 = (ImageView) findViewById(R.id.button2);
		imgButton3 = (ImageView) findViewById(R.id.button3);
		imgButton4 = (ImageView) findViewById(R.id.button4);
		imgButton5 = (ImageView) findViewById(R.id.button5);

		queueHolder = (LinearLayout) this.findViewById(R.id.QueueHolder);
		buttonHolder = this.findViewById(R.id.buttonHolder);
		albumArtView = (ImageView) this.findViewById(R.id.album_currently_playing);
		albumHolder = (LinearLayout) this.findViewById(R.id.AlbumHolder);

		queueArtView1 = (ImageView) this.findViewById(R.id.album_queue1);
		queueArtView2 = (ImageView) this.findViewById(R.id.album_queue2);
		queueArtView3 = (ImageView) this.findViewById(R.id.album_queue3);
		queueArtView4 = (ImageView) this.findViewById(R.id.album_queue4);
		queueArtView5 = (ImageView) this.findViewById(R.id.album_queue5);
		
		albumArtView.setOnClickListener(this);

		imgButton1.setOnClickListener(this);
		imgButton2.setOnClickListener(this);		
		imgButton3.setOnClickListener(this);		
		imgButton4.setOnClickListener(this);
		imgButton5.setOnClickListener(this);
		
		queueArtView1.setOnClickListener(this);
		queueArtView2.setOnClickListener(this);
		queueArtView3.setOnClickListener(this);
		queueArtView4.setOnClickListener(this);
		queueArtView5.setOnClickListener(this);

		trackInfoBox.setOnClickListener(this);

		if (getResources().getConfiguration().orientation == 1) 
		{ // Portrait
			add = (com.google.ads.AdView) findViewById(R.id.ContainerForAdd);
		}
		
		App.prefs = PreferenceManager.getDefaultSharedPreferences(getBaseContext());
		MusicStopReceiver.setStopPlayerListener(this);
	}
	
	@Override
	protected void onPostCreate(Bundle savedInstanceState) {
		onClick(imgButton5);
		super.onPostResume();		
	};
		
	@Override
	public void onWindowFocusChanged(boolean hasFocus) {
		super.onWindowFocusChanged(hasFocus);
		if (!hasFocus) return;
		SetSizes();
		
		background.setBackgroundColor(App.BackgroundColor);
		setGradientOnTrackInfoBox();
		//Adjust for bigger title box		
		int newWidth = (trackInfoBox.getMeasuredHeight() > 140) ? LayoutParams.WRAP_CONTENT : 1500;
		
		trackTitle.getLayoutParams().width = newWidth;
		albumTitle.getLayoutParams().width = newWidth;		
		
		if (MusicService.mState == State.Playing || MusicService.mState == State.Preparing || MusicService.mState == State.Retrieving) {			
			mHandler.post(mUpdateTimeTask);		
		}	
	}

	private void SetSizes() {
		int deviceDesktopWidth = background.getMeasuredWidth();
		int smallBitmapSize = deviceDesktopWidth / 5;
						
		
		if (getResources().getConfiguration().orientation == 1) 
		{ // Portrait			
			add.loadAd(new AdRequest());
			queueHolder.getLayoutParams().height = smallBitmapSize;
			buttonHolder.getLayoutParams().height = (int) (0.8 * smallBitmapSize);
			
			
			int delta = add.getMeasuredHeight() + trackInfoBox.getMeasuredHeight();
			if (delta == 0) delta = 229;
			
			albumArtView.getLayoutParams().height = background.getMeasuredHeight() - delta 
					  - buttonHolder.getMeasuredHeight() 
					  - queueHolder.getMeasuredHeight();			
		}
		else {
			smallBitmapSize = background.getMeasuredHeight() / 5;
			queueHolder.getLayoutParams().width = smallBitmapSize;
			
			int bHeight = (int) (0.8 * smallBitmapSize);
			buttonHolder.getLayoutParams().width = bHeight;			
			albumHolder.getLayoutParams().width = background.getMeasuredWidth() - smallBitmapSize - bHeight;			
		}
	}

	private Runnable mUpdateTimeTask = new Runnable() {
		

		public void run() {
			updateTimeLeft();
			mHandler.postDelayed(this, 1000);
			if (QueueRetrieverAsync.NewData || DataRetrieverAsync.NewData) updateInterfaceElements(false);
			if (clearInterface) {				
				prepareInterface(0);
				clearInterface = false;
			}
		}		
	};
	
	private Runnable mUpdateAlbumAndQueueTask = new Runnable() {
		public void run() {
			new DataRetrieverAsync().execute();
			new QueueRetrieverAsync().execute();
		}
	};
			
	public void updateInterfaceElements(boolean forceRefresh) {
		if (App.selectedStation == 0)
			return;
				
		if (DataRetrieverAsync.NewData || forceRefresh) {			
			albumTitle.setText(App.CurrentAlbum());
			
			insertTitleText();
			
			composerTitle.setText(App.CurrentArtist());
			
			background.setBackgroundColor(App.BackgroundColor); 
			albumArtView.setImageBitmap((DataRetrieverAsync.bitmap != null) ? DataRetrieverAsync.bitmap :BitmapFactory.decodeResource(getResources(), App.LogoFileName));
			setGradientOnTrackInfoBox();
						
			DataRetrieverAsync.NewData = false;
			mHandler.postDelayed(mUpdateAlbumAndQueueTask, App.PlayTimeDiffMsek);
		}

		if ((QueueRetrieverAsync.NewData() || forceRefresh) && QueueRetrieverAsync.Bitmaps != null) {
			queueArtView1.setImageBitmap(QueueRetrieverAsync.Bitmaps[0]);
			queueArtView2.setImageBitmap(QueueRetrieverAsync.Bitmaps[1]);
			queueArtView3.setImageBitmap(QueueRetrieverAsync.Bitmaps[2]);
			queueArtView4.setImageBitmap(QueueRetrieverAsync.Bitmaps[3]);			
			queueArtView5.setImageBitmap(QueueRetrieverAsync.Bitmaps[4]);		
			QueueRetrieverAsync.NewData = false;
		}	
		
		SetSizes();
	}

	private void insertTitleText() {
		trackTitle.setText(App.TimeLeft + App.CurrentTrack());		
	};

	void startStreaming(Integer stationId) {		
		if (!detectInternetSpeed()) {
			Toast.makeText(getApplicationContext(), "No internet connection detected", Toast.LENGTH_SHORT).show();
			return;			
		}		
		
		if (App.StreamUrl.length() > 0) {
			Intent i = new Intent(MusicService.ACTION_URL);
			Uri uri = Uri.parse(App.StreamUrl);
			i.setData(uri);
			startService(i);
			
			mHandler.post(mUpdateTimeTask);
			mHandler.post(mUpdateAlbumAndQueueTask);
			MusicService.setPlayerStoppedListener(this);
			
			Toast.makeText(getApplicationContext(), "Press album art to stop stream.", Toast.LENGTH_SHORT).show();
		}
	}

	private void prepareInterface(int stationId) {
		App.SetStationSpecifics(stationId);
		mHandler.removeCallbacks(mUpdateTimeTask);
		
		albumTitle.setText("");
		trackTitle.setText("");
		composerTitle.setText("");		
		queueArtView1.setImageBitmap(null);
		queueArtView2.setImageBitmap(null);
		queueArtView3.setImageBitmap(null);
		queueArtView4.setImageBitmap(null);
		queueArtView5.setImageBitmap(null);
		
		background.setBackgroundColor(App.BackgroundColor);
		albumArtView.setImageBitmap((App.LogoFileName == 0) ? null : BitmapFactory.decodeResource(getResources(), App.LogoFileName));
		setGradientOnTrackInfoBox();				 
				
	}

	private void setGradientOnTrackInfoBox() {
		int[] colors = new int[] { App.BackgroundColor, App.TitleColor};		
		GradientDrawable gd;
		
		if (getResources().getConfiguration().orientation == 1) { // Portrait			
			gd = new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM, colors);
		}
		else {
			gd = new GradientDrawable(GradientDrawable.Orientation.RIGHT_LEFT, colors);
			albumArtView.setBackgroundDrawable(gd);		
		}
		trackInfoBox.setBackgroundDrawable(gd);
	}

	@Override
	public boolean onKeyDown(int keyCode, KeyEvent event) {
		switch (keyCode) {		
		case KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE:
		case KeyEvent.KEYCODE_HEADSETHOOK:
			clearInterface = true;
			App.selectedStation = 0;
			MusicService.mState = State.Stopped;
			StopPlayer();
			stopService(new Intent(this, MusicService.class));
			return true;
		}
		return super.onKeyDown(keyCode, event);
	}

	@Override
	public void onResume() {
		if (App.selectedStation > 0) {
			updateInterfaceElements(true);	
			mHandler.post(mUpdateTimeTask);
			mHandler.post(mUpdateAlbumAndQueueTask);
		}		
		super.onResume();
	}

	@Override
	public void onPause() {
		mHandler.removeCallbacks(mUpdateTimeTask);
		mHandler.removeCallbacks(mUpdateAlbumAndQueueTask);		
		super.onPause();
	}

	@Override
	public boolean onCreateOptionsMenu(Menu menu) {
		MenuInflater inflater = getMenuInflater();
		inflater.inflate(R.menu.settingsmenu, menu);
		return true;
	}

	@Override
	public boolean onOptionsItemSelected(MenuItem item) {
		// Handle item selection
		switch (item.getItemId()) {
		case R.id.preferences_item:
			Intent settingsActivity = new Intent(getBaseContext(), Preferences.class);
			startActivity(settingsActivity);
			return true;
		case R.id.goto_site:
			if (App.SiteUrl.length() > 1) {
				Intent browse = new Intent( Intent.ACTION_VIEW , Uri.parse( App.SiteUrl ) );
				startActivity( browse );
			}			    
			return true;
		default:
			return super.onOptionsItemSelected(item);
		}		
	}

	public void onClick(View target) {
		int stationClicked = 0;
		long timeSinceLastClick = new Date().getTime() - timeStamp.getTime();
		if (timeSinceLastClick < 1000)
			return; // No double click!
		
		if (target == imgButton1 )
			stationClicked = 1;
		if (target == imgButton2 )
			stationClicked = 2;
		if (target == imgButton3 )
			stationClicked = 3;
		if (target == imgButton4 )
			stationClicked = 4;
		if (target == imgButton5 )
			stationClicked = 5;

		if (stationClicked == App.selectedStation || target == albumArtView) {			
			StopPlayer();
			return;
		}
		if (stationClicked > 0) {
			StopPlayer();
			prepareInterface(stationClicked);	
			
			startStreaming(stationClicked);
			return;
		}

		timeStamp = new Date();

		if (target == trackInfoBox)
			ShowRequestPopup(-1);
		if (target == queueArtView1)
			ShowRequestPopup(0);
		if (target == queueArtView2)
			ShowRequestPopup(1);
		if (target == queueArtView3)
			ShowRequestPopup(2);
		if (target == queueArtView4)
			ShowRequestPopup(3);
		if (target == queueArtView5)
			ShowRequestPopup(4);

	}

	private void StopPlayer() {		
		
		MusicService.setPlayerStoppedListener(null);
		
		stopService(new Intent(this, MusicService.class));
		mHandler.removeCallbacks(mUpdateTimeTask);
		mHandler.removeCallbacks(mUpdateAlbumAndQueueTask);
		QueueRetrieverAsync.NewData = false;
		DataRetrieverAsync.NewData = false;
		
		try {
			prepareInterface(0);
		} catch (Exception e) {		}
	}

	private void ShowRequestPopup(int queueNumber) {
		LinearLayout.LayoutParams layoutHeader = new LinearLayout.LayoutParams(
				LinearLayout.LayoutParams.WRAP_CONTENT,
				LinearLayout.LayoutParams.WRAP_CONTENT);
		layoutHeader.setMargins(5, 5, 5, 5);
		layoutHeader.gravity = Gravity.CENTER;

		LinearLayout l = new LinearLayout(this);
		l.setLayoutParams(layoutHeader);
		l.setOrientation(LinearLayout.VERTICAL);
		l.setBackgroundDrawable(getResources().getDrawable(R.drawable.border));

		PopupWindow pw = new PopupWindow(l,
				LinearLayout.LayoutParams.WRAP_CONTENT,
				LinearLayout.LayoutParams.WRAP_CONTENT, true);
		pw.setBackgroundDrawable(new BitmapDrawable());

		// Header
		TextView Header = new TextView(this);
		Header.setText("Request details");
		Header.setBackgroundColor(App.BackgroundColor);
		Header.setLayoutParams(layoutHeader);
		l.addView(Header);

		LinearLayout.LayoutParams layoutText = new LinearLayout.LayoutParams(
				LinearLayout.LayoutParams.WRAP_CONTENT,
				LinearLayout.LayoutParams.WRAP_CONTENT);
		layoutText.setMargins(5, 5, 5, 5);

		TextView PopupAlbum = new TextView(this);
		TextView PopupTrack = new TextView(this);
		TextView PopupUserName = new TextView(this);
		TextView PopupUserMessage = new TextView(this);

		PopupAlbum.setLayoutParams(layoutText);
		PopupTrack.setLayoutParams(layoutText);
		PopupUserName.setLayoutParams(layoutText);
		PopupUserMessage.setLayoutParams(layoutText);

		try {
			if (queueNumber == -1) { // Currently playing!
				PopupAlbum.setText(App.CurrentAlbum());
				PopupTrack.setText(App.CurrentTrack());
				PopupUserName.setText("Request By: " + App.RequestedBy());
				PopupUserMessage.setText("-");
			} else {
				PopupAlbum.setText(QueueRetrieverAsync.Albums[queueNumber]);
				PopupTrack.setText(QueueRetrieverAsync.Tracks[queueNumber]);
				PopupUserName.setText("Request By: "
						+ QueueRetrieverAsync.Users[queueNumber]);
				PopupUserMessage.setText("- "
						+ App.cleanText(QueueRetrieverAsync.UserMessages[queueNumber]));
			}
		}
		catch (Exception ex) {}
		l.addView(PopupAlbum);
		l.addView(PopupTrack);
		l.addView(PopupUserName);
		l.addView(PopupUserMessage);

		pw.showAtLocation(this.findViewById(R.id.llBackground), Gravity.CENTER,
				0, 0);
	}

	private boolean detectInternetSpeed() {
		boolean isConnectionFast = Connectivity.isConnectedFast(this);
		boolean autoAdjust = App.prefs.getBoolean("useautoadjust", true);
		
		if (Connectivity.isConnected(this) && !isConnectionFast && autoAdjust) {
			Toast.makeText(getApplicationContext(), "Low internet connection detected. Autoswitching to low quality Stream.", Toast.LENGTH_SHORT).show();
			App.RecommendLowStream = true;			
		}
		
		if (!Connectivity.isConnected(this) && autoAdjust)
			return false;
		
		return true;
	}
	
	private void updateTimeLeft() {
		try {
			App.playtimeLeftSec = (int)((App.PlayTimeDiffMsek - (new Date().getTime() - App.SystemPlayStart.getTime())) / 1000);
			if (App.playtimeLeftSec < 0) {
				App.playtimeLeftSec = 0;
				return;			
			}
			int minutes = Math.round(App.playtimeLeftSec / 60);
			String seconds = String.valueOf(Math.round(App.playtimeLeftSec - minutes * 60));
	
			if (seconds.length() == 1)
				App.TimeLeft = "(" + minutes + ":0" + seconds + ") ";
			else
				App.TimeLeft = "(" + minutes + ":" + seconds + ") ";
			
			insertTitleText();
		}
		catch (Exception ex) {}
	}
	
	@Override
	public void onBackPressed() {
		long timeSinceLastClick = new Date().getTime() - firstBackClick.getTime();
		if (timeSinceLastClick > 2000) {
			Toast.makeText(getApplicationContext(), "Press again to exit", Toast.LENGTH_SHORT).show();
			firstBackClick = new Date();
			return;
		} else {
			prepareInterface(0);
			stopService(new Intent(this, MusicService.class));
			mHandler.removeCallbacks(mUpdateTimeTask);
			mHandler.removeCallbacks(mUpdateAlbumAndQueueTask);
			finish();
		}
	}

	
	public void playerStopped() {
		clearInterface = true;
	}

	public void Stop() {
		StopPlayer();
	}	
}
