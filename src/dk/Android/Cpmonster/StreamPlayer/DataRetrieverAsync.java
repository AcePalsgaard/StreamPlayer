package dk.Android.Cpmonster.StreamPlayer;

/* Class DataRetrieverAsync.java 
 * by Christian Münster
 *
 */

import java.io.InputStream;
import java.net.URL;
import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.Date;

import org.ksoap2.SoapEnvelope;
import org.ksoap2.serialization.PropertyInfo;
import org.ksoap2.serialization.SoapObject;
import org.ksoap2.serialization.SoapSerializationEnvelope;
import org.ksoap2.transport.HttpTransportSE;

import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.os.AsyncTask;
import android.util.Log;
//import android.util.Log;

public class DataRetrieverAsync extends AsyncTask<String, Void, Void> {
	String NAMESPACE = "http://24seven.fm/FM24seven.wsdl";

	static boolean errorReadingData = false;
	Integer SiteIndex = 0;
	public SoapObject result;
	static Bitmap bitmap = null;
	public static boolean NewData = false;

	protected void onPostExecute(final Void unused) {
		NewData = true;
		
		Intent intent = new Intent();
		intent.setAction("de.vogella.android.mybroadcast");
		//SendBroadcast(intent); 
	}

	@Override
	protected Void doInBackground(String... arg0) {
		errorReadingData = false;
		if (GetCurrentlyPlaying())
			TransferData();
		else
			errorReadingData = true;

		if (App.DisableAlbumCovers) {
			bitmap = null;
		}

		return null;
	}

	public Boolean GetCurrentlyPlaying() {
		String METHOD_NAME = "GetCurrentlyPlaying";
		String siteURL = App.SiteUrl;
		
		SoapObject request = new SoapObject(NAMESPACE, METHOD_NAME);
		request.addProperty(getCover(false));

		SoapSerializationEnvelope envelope = new SoapSerializationEnvelope(SoapEnvelope.VER11);
		envelope.dotNet = true;
		envelope.setOutputSoapObject(request); // prepare request
		String webService = siteURL + "/soap/FM24seven.php";
		
		try {
			if (siteURL.length() == 0)
				return false;

			HttpTransportSE httpTransport = new HttpTransportSE(webService);
			//Log.v("24Seven WebService", webService);

			httpTransport.call(NAMESPACE + METHOD_NAME, envelope); // send
			result = (SoapObject) envelope.getResponse(); // get
		} catch (Exception e) {
			Log.e("24Seven GetCurrentlyPlaying error", e.getMessage() == null ? "" : e.getMessage());
			return false;
		}
		return true;
	}

	private void TransferData() {
		try {
			String link = result.getPropertyAsString("CoverLink");
			if (link.length() > 0 && !App.DisableAlbumCovers) {

				if (!App.UseLowStream())
					link = link.replace("/cover/", "/cover/500/");

				DataRetrieverAsync.bitmap = loadBitmap(link);

				if (DataRetrieverAsync.bitmap == null) { // No high def album found. 
					String fallBackUrl = link.replace("/500", "");
					DataRetrieverAsync.bitmap = loadBitmap(fallBackUrl);
				}
			}

			long length = Long.parseLong(result.getPropertyAsString("Length"));
			long diff = 0;
			Date playStart = convertToDate(result
					.getPropertyAsString("PlayStart"));
			Date systemTime = convertToDate(result
					.getPropertyAsString("SystemTime"));

			diff = Date.UTC(systemTime.getYear() - 1900, systemTime.getMonth(),
					systemTime.getDay(), systemTime.getHours(),
					systemTime.getMinutes(), systemTime.getSeconds())
					- Date.UTC(playStart.getYear() - 1900,
							playStart.getMonth(), playStart.getDay(),
							playStart.getHours(), playStart.getMinutes(),
							playStart.getSeconds());

			long timeDiff = length - diff;

			App.PlayTimeDiffMsek = timeDiff + 12000;
			App.SystemPlayStart = new Date();
			App.CurrentArtist = result.getPropertyAsString("Artist");
			App.CurrentAlbum = result.getPropertyAsString("Album");
			App.CurrentTrack = result.getPropertyAsString("Track");
			App.RequestedBy = result.getPropertyAsString("RequestedBy");			
		} 
		catch (Exception ex) {
			//Log.e("24Seven TransferData", ex.getMessage());
		}
	}

	public Bitmap loadBitmap(String url) {
		try {
			// Fist we try the high definition
			Object inputStream = new URL(url).getContent();

			if (inputStream != null)
				return BitmapFactory.decodeStream((InputStream) inputStream);

		} catch (Exception ex) {
			//Log.e("24Seven loadBitmap", ex.getMessage());
			return null;
		}
		return null;
	}

	static Date convertToDate(String dateString) {
		String partDate = dateString.split("T")[0];
		String partTime = dateString.split("T")[1];

		// 2012-02-27T15:43:05
		SimpleDateFormat curFormater = new SimpleDateFormat(
				"yyyy-MM-dd HH:mm:ss");
		Date dateObj = null;

		try {
			dateObj = curFormater.parse(partDate + " " + partTime);
		} catch (ParseException e) {
			//Log.e("24Seven convertToDate", e.getMessage());
		}
		return dateObj;
	}

	private PropertyInfo getCover(boolean value) {
		PropertyInfo pi2 = new PropertyInfo();
		pi2.setName("GetCover");
		pi2.setValue(value);
		pi2.setType(boolean.class);

		return pi2;
	}
}
