package dk.Android.Cpmonster.StreamPlayer;

import java.util.Date;
import java.util.HashMap;

import android.content.SharedPreferences;
import android.graphics.Color;

	public class App {	
	
	static boolean useLowStreamPreference;
	static boolean RecommendLowStream;	
	static int selectedStation;
	static SharedPreferences prefs;
	public static String SiteUrl = "http://24seven.fm";
	public static String StreamUrl;
	public static String StationName;	
	public static int BackgroundColor;
	public static int TitleColor;
	public static String CurrentArtist;
	public static String CurrentAlbum;
	public static String CurrentTrack;
	public static Date SystemPlayStart;
	public static String TimeLeft = "";
	public static int playtimeLeftSec = 0;
	public static long PlayTimeDiffMsek = 0;
	public static String RequestedBy;	
	public static int LogoFileName;
	public static boolean DisableAlbumCovers;
	public static boolean AutoAdjustToLowStream;
	
	private static HashMap<String,String> htmlEntities;
	public static boolean usingBigTitleBox;
	  static {
	    htmlEntities = new HashMap<String,String>();
	    htmlEntities.put("&lt;","<")    ; htmlEntities.put("&gt;",">");
	    htmlEntities.put("&amp;","&")   ; htmlEntities.put("&quot;","\"");
	    htmlEntities.put("&agrave;","à"); htmlEntities.put("&Agrave;","À");
	    htmlEntities.put("&acirc;","â") ; htmlEntities.put("&auml;","ä");
	    htmlEntities.put("&Auml;","Ä")  ; htmlEntities.put("&Acirc;","Â");
	    htmlEntities.put("&aring;","å") ; htmlEntities.put("&Aring;","Å");
	    htmlEntities.put("&aelig;","æ") ; htmlEntities.put("&AElig;","Æ" );
	    htmlEntities.put("&ccedil;","ç"); htmlEntities.put("&Ccedil;","Ç");
	    htmlEntities.put("&eacute;","é"); htmlEntities.put("&Eacute;","É" );
	    htmlEntities.put("&egrave;","è"); htmlEntities.put("&Egrave;","È");
	    htmlEntities.put("&ecirc;","ê") ; htmlEntities.put("&Ecirc;","Ê");
	    htmlEntities.put("&euml;","ë")  ; htmlEntities.put("&Euml;","Ë");
	    htmlEntities.put("&iuml;","ï")  ; htmlEntities.put("&Iuml;","Ï");
	    htmlEntities.put("&ocirc;","ô") ; htmlEntities.put("&Ocirc;","Ô");
	    htmlEntities.put("&ouml;","ö")  ; htmlEntities.put("&Ouml;","Ö");
	    htmlEntities.put("&oslash;","ø") ; htmlEntities.put("&Oslash;","Ø");
	    htmlEntities.put("&szlig;","ß") ; htmlEntities.put("&ugrave;","ù");
	    htmlEntities.put("&Ugrave;","Ù"); htmlEntities.put("&ucirc;","û");
	    htmlEntities.put("&Ucirc;","Û") ; htmlEntities.put("&uuml;","ü");
	    htmlEntities.put("&Uuml;","Ü")  ; htmlEntities.put("&nbsp;"," ");
	    htmlEntities.put("&copy;","\u00a9");
	    htmlEntities.put("&reg;","\u00ae");
	    htmlEntities.put("&euro;","\u20a0");
	    htmlEntities.put("&deg;","°");
	  }
	
	App (SharedPreferences prefs)	{
		App.prefs = prefs;
	}
	
	public static Boolean UseLowStream() {
		if (App.useLowStreamPreference || (App.RecommendLowStream && App.AutoAdjustToLowStream))
			return true;
		return false;
	}	
	
	public static String cleanText(String stringExtra) {
		return unescapeHTML(stringExtra);
	}
	
	public static final String unescapeHTML(String source) {
	      int i, j;

	      boolean continueLoop;
	      int skip = 0;
	      do {
	         continueLoop = false;
	         i = source.indexOf("&", skip);
	         if (i > -1) {
	           j = source.indexOf(";", i);
	           if (j > i) {
	             String entityToLookFor = source.substring(i, j + 1);
	             String value = (String) htmlEntities.get(entityToLookFor);
	             if (value != null) {
	               source = source.substring(0, i)
	                        + value + source.substring(j + 1);
	               continueLoop = true;
	             }
	             else if (value == null){
	                skip = i+1;
	                continueLoop = true;
	             }
	           }
	         }
	      } while (continueLoop);
	      return source;
	  }
				
	
	public static void SetStationSpecifics(int stationId) {		
		App.selectedStation = stationId;
		App.useLowStreamPreference = prefs.getBoolean("uselowstream", false);
		App.DisableAlbumCovers = prefs.getBoolean("disableart", false);
		App.AutoAdjustToLowStream = prefs.getBoolean("useautoadjust", true);
		
		StreamUrl = "";
		SiteUrl = "http://24seven.fm";
		StationName = "Choose";
		BackgroundColor = Color.rgb(0, 0, 0);
		TitleColor = Color.rgb(0, 0, 0);
		LogoFileName = 0;
		App.PlayTimeDiffMsek = 0;
		CurrentAlbum = "";
		CurrentArtist = "";
		CurrentTrack = "";
		
		
		switch (App.selectedStation) {
		case 1:
			if (App.UseLowStream())
				StreamUrl = "http://lo.adagio.fm";				
			else
				StreamUrl = "http://hi5.adagio.fm";
			
			SiteUrl = "http://adagio.fm";
			StationName = "Adagio.FM";
			
			BackgroundColor  = Color.rgb(34, 17, 0);			
			TitleColor = Color.rgb(107, 76, 51);
			LogoFileName = R.drawable.logo_afm_200x200;			
			break;
		case 2:
			if (UseLowStream())
				StreamUrl = "http://lo.entranced.fm";				
			else
				StreamUrl = "http://hi5.entranced.fm";
			
			SiteUrl = "http://entranced.fm";
			StationName = "Entranced.FM";
			
			BackgroundColor = Color.rgb(34, 34, 0);
			TitleColor = Color.rgb(102, 102, 51);
			LogoFileName = R.drawable.logo_efm_g200x200;
			break;
		case 3:
			if (UseLowStream())
				StreamUrl = "http://lo.1980s.fm";				
			else
				StreamUrl = "http://hi5.1980s.fm";
			SiteUrl = "http://1980s.fm";
			StationName = "1980s.FM";
			BackgroundColor = Color.rgb(17, 0, 0);
			TitleColor = Color.rgb(102, 51, 76);
			LogoFileName = R.drawable.logo_1980s_200x200;
			break;
		case 4:
			if (UseLowStream())
				StreamUrl = "http://lo.death.fm";				
			else
				StreamUrl = "http://hi5.death.fm";
			SiteUrl = "http://death.fm";
			StationName = "Death.FM";
			BackgroundColor = Color.rgb(0, 0, 0);
			TitleColor = Color.rgb(34, 34, 34);
			LogoFileName = R.drawable.logo_dfm_200x200;
			break;
		case 5:			
			if (UseLowStream())
				StreamUrl = "http://lo.streamingsoundtracks.com";				
			else
				StreamUrl = "http://hi5.streamingsoundtracks.com";
			SiteUrl = "http://www.streamingsoundtracks.com";
			StationName = "SST";
			BackgroundColor = Color.rgb(0, 0, 68);
			TitleColor = Color.rgb(51, 51, 102);
			LogoFileName = R.drawable.logo_sst_v200x200;
			break;
		}
	}

	public static String CurrentTrack() {		
		return cleanText(App.CurrentTrack);
	}
	
	public static String RequestedBy() {		
		return cleanText(App.RequestedBy);
	}

	public static String CurrentAlbum() {
		return cleanText(App.CurrentAlbum);
	}

	public static String CurrentArtist() {
		return cleanText(App.CurrentArtist);
	}
}
