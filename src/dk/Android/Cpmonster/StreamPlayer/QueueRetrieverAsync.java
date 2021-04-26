package dk.Android.Cpmonster.StreamPlayer;

import java.io.InputStream;
import java.net.URL;

import org.ksoap2.SoapEnvelope;
import org.ksoap2.serialization.PropertyInfo;
import org.ksoap2.serialization.SoapObject;
import org.ksoap2.serialization.SoapSerializationEnvelope;
import org.ksoap2.transport.HttpTransportSE;

import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.os.AsyncTask;
//import android.util.Log;

public class QueueRetrieverAsync extends AsyncTask<String, Void, Void> {
	public static final String BROADCAST_ACTION = "dk.Android.Cpmonster.StreamPlayer.displayqueue";

	String NAMESPACE = "http://24seven.fm/FM24seven.wsdl";
	Integer SiteIndex = 0;
	public SoapObject result;

	static boolean errorReadingQueue = false;
	static Bitmap[] Bitmaps;
	static String[] Users;
	static String[] UserMessages;
	static String[] Albums;
	static String[] Artists;
	static String[] Tracks;

	public static boolean NewData;

	protected void onPreExecute() {
		Bitmaps = new Bitmap[5];
		Users = new String[5];
		UserMessages = new String[5];
		Albums = new String[5];
		Artists = new String[5];
		Tracks = new String[5];
	}

	public Boolean GetQueue() {
		String METHOD_NAME = "GetQueue";
		String siteURL = App.SiteUrl;

		try {
			if (siteURL.length() == 0)
				return false;

			SoapObject request = new SoapObject(NAMESPACE, METHOD_NAME);
			request.addProperty(noOfEntries());
			request.addProperty(getCover(false));

			SoapSerializationEnvelope envelope = new SoapSerializationEnvelope(
					SoapEnvelope.VER11);
			envelope.dotNet = true;
			envelope.setOutputSoapObject(request); // prepare request

			String webService = siteURL + "/soap/FM24seven.php";
			HttpTransportSE httpTransport = new HttpTransportSE(webService);
			// Log.v("24Seven: " + METHOD_NAME, "WebService Loading: " +
			// webService);

			httpTransport.call(NAMESPACE + METHOD_NAME, envelope); // send
			result = (SoapObject) envelope.getResponse(); // get

		} catch (Exception e) {
			
			return false;
		}
		return true;
	}

	protected void onPostExecute(final Void unused) {
		NewData = true;
		
		
		
		
	}

	private void TransferData() {
		try {
			for (int itemNo = 0; itemNo < 5; itemNo++) {
				SoapObject entry = (SoapObject) result.getProperty(itemNo);

				String Message = GetProperty(entry, "Message");
				String RequestedBy = GetProperty(entry, "RequestedBy");
				String Album = GetProperty(entry, "Album");
				String Track = GetProperty(entry, "Track");
				String coverLink = entry.getPropertyAsString("CoverLink");

				// String Artist = entry.getPropertyAsString("Artist");

				if (coverLink.length() > 0) {

					if (App.UseLowStream())
						coverLink = coverLink.replace("/cover/", "/cover/040/");
					UserMessages[itemNo] = Message;
					Users[itemNo] = RequestedBy;
					Albums[itemNo] = Album;
					Tracks[itemNo] = Track;
					// Artists[itemNo] = Artist;

					if (!App.DisableAlbumCovers) {
						Bitmaps[itemNo] = BitmapFactory
								.decodeStream((InputStream) new URL(coverLink)
										.getContent());					
					} else
						Bitmaps[itemNo] = null;

				}
			}
		} catch (Exception e) {
			//Log.e("24Seven Transfer Data ", "" + e.getMessage());
		}
	}

	@Override
	protected Void doInBackground(String... params) {
		errorReadingQueue = false;
		if (GetQueue())
			TransferData();
		else
			errorReadingQueue = true;
		return null;
	}

	private PropertyInfo getCover(boolean value) {
		PropertyInfo pi2 = new PropertyInfo();
		pi2.setName("GetCover");
		pi2.setValue(value);
		pi2.setType(boolean.class);

		return pi2;
	}

	private PropertyInfo noOfEntries() {
		PropertyInfo pi2 = new PropertyInfo();
		pi2.setName("NoOfEntries");
		pi2.setValue(5);
		pi2.setType(int.class);

		return pi2;
	}

	String GetProperty(SoapObject entryObject, String propertyName) {
		try {
			return App.cleanText(entryObject.getPropertyAsString(propertyName));
		} 
		catch (Exception ex) {
			//Log.e("24Seven getProperty: '",	propertyName + "' / " + ex.getMessage());
			return "";
		}
	}
	
	static Boolean NewData() {		
		if (Bitmaps == null) return false;
		return NewData;
	}
}