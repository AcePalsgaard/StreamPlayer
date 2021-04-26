package dk.Android.Cpmonster.StreamPlayer;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import dk.Android.Cpmonster.StreamPlayer.MusicService.State;

public class MusicStopReceiver extends BroadcastReceiver {
	@Override
	public void onReceive(Context context, Intent intent) {
		String action = intent.getAction();
		
		if (action.equals("resume")) {
			context.startService(new Intent(MusicService.ACTION_URL));
		}
		else {			
			MusicService.mState = State.Stopped;
			App.selectedStation = 0;
			
			if(onStopPlayer != null)
				onStopPlayer.Stop();
		}
	}
	
	public static interface StopPlayerListener {
        public void Stop();
    }	
	
	public static StopPlayerListener onStopPlayer;
	
	public static void setStopPlayerListener(StopPlayerListener l){
		onStopPlayer = l;
	}
	
}
