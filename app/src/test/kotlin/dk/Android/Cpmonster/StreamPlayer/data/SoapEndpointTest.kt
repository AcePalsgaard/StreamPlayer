package dk.Android.Cpmonster.StreamPlayer.data

import junit.framework.TestCase.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody

class SoapEndpointTest {

    @Test
    fun testWsdlAccessibility() {
        val client = OkHttpClient()
        val url = "http://www.streamingsoundtracks.com/soap/FM24seven.wsdl"

        val request = Request.Builder()
            .url(url)
            .get()
            .build()

        client.newCall(request).execute().use { response ->
            val body = response.body.string()
            println("WSDL length: ${body.length}")

            assertEquals(200, response.code)
        }
    }

    @Test
    fun testWsdlHttpsRedirectAccessibility() {
        val client = OkHttpClient()
        val url = "https://www.streamingsoundtracks.com/soap/FM24seven.wsdl"

        val request = Request.Builder()
            .url(url)
            .get()
            .build()

        client.newCall(request).execute().use { response ->
            val body = response.body.string()
            println("WSDL HTTPS code: ${response.code}, length: ${body.length}")

            assertEquals(200, response.code)
        }
    }

    @Test
    fun printWsdlContent() {
        val client = OkHttpClient()
        val url = "http://www.streamingsoundtracks.com/soap/FM24seven.wsdl"
        val request = Request.Builder().url(url).get().build()

        client.newCall(request).execute().use { response ->
            println(response.body.string())
        }
    }

    @Test
    fun testRestApiDiscovery() {
        val client = OkHttpClient()
        val url = "http://www.streamingsoundtracks.com/api/"

        val request = Request.Builder()
            .url(url)
            .get()
            .build()

        client.newCall(request).execute().use { response ->
            println("Code: ${response.code}")
            val bytes = response.body.bytes()
            println("Byte count: ${bytes.size}")
            println("Body: '${String(bytes, Charsets.UTF_8).take(300)}'")
        }
    }

    @Test
    fun testGetIndexOrRoot() {
        val client = OkHttpClient()
        val url = "http://www.streamingsoundtracks.com/"

        val request = Request.Builder()
            .url(url)
            .get()
            .build()

        client.newCall(request).execute().use { response ->
            println("Code: ${response.code}")
            val bytes = response.body.bytes()
            println("Byte count: ${bytes.size}")
            println("Body: '${String(bytes, Charsets.UTF_8).take(200)}'")
        }
    }

    @Test
    fun dumpRawResponseHeadersAndBody() {
        val client = OkHttpClient.Builder().followRedirects(true).followSslRedirects(true).build()
        val url = "http://www.streamingsoundtracks.com/soap/FM24seven.php"
        val mediaType = "text/xml; charset=utf-8".toMediaType()

        val envelope = """
            <envelope><body/></envelope>
        """.trimIndent()

        val request = Request.Builder()
            .url(url)
            .post(envelope.toRequestBody(mediaType))
            .build()

        client.newCall(request).execute().use { response ->
            println("Code: ${response.code}")
            println("Headers: ${response.headers}")
            val bytes = response.body.bytes()
            println("Byte count: ${bytes.size}")
            println("Body: '${String(bytes, Charsets.UTF_8)}'")
        }
    }

    @Test
    fun testGetCurrentlyPlayingNoSoapAction() {
        val client = OkHttpClient()
        val url = "http://www.streamingsoundtracks.com/soap/FM24seven.php"
        val envelope = """
            <?xml version="1.0" encoding="UTF-8"?>
            <SOAP-ENV:Envelope xmlns:SOAP-ENV="http://schemas.xmlsoap.org/soap/envelope/"
                               xmlns:ns1="http://24seven.fm/FM24seven.wsdl"
                               xmlns:xsi="http://www.w3.org/2001/XMLSchema-instance"
                               xmlns:xsd="http://www.w3.org/2001/XMLSchema"
                               SOAP-ENV:encodingStyle="http://schemas.xmlsoap.org/soap/encoding/">
              <SOAP-ENV:Body>
                <ns1:GetCurrentlyPlaying>
                  <GetCover xsi:type="xsd:boolean">false</GetCover>
                </ns1:GetCurrentlyPlaying>
              </SOAP-ENV:Body>
            </SOAP-ENV:Envelope>
        """.trimIndent()

        val request = Request.Builder()
            .url(url)
            .post(envelope.toRequestBody("text/xml; charset=utf-8".toMediaType()))
            .build()

        client.newCall(request).execute().use { response ->
            println("Code: ${response.code}")
            println("Body: ${response.body.string()}")
        }
    }

    @Test
    fun testGetCurrentlyPlayingAndPrint() {
        val client = OkHttpClient()
        val url = "http://www.streamingsoundtracks.com/soap/FM24seven.php"
        val mediaType = "text/xml; charset=utf-8".toMediaType()

        val envelope = """
            <?xml version="1.0" encoding="UTF-8"?>
            <SOAP-ENV:Envelope xmlns:SOAP-ENV="http://schemas.xmlsoap.org/soap/envelope/"
                               xmlns:ns1="http://24seven.fm/FM24seven.wsdl"
                               xmlns:xsi="http://www.w3.org/2001/XMLSchema-instance"
                               xmlns:xsd="http://www.w3.org/2001/XMLSchema"
                               xmlns:SOAP-ENC="http://schemas.xmlsoap.org/soap/encoding/"
                               SOAP-ENV:encodingStyle="http://schemas.xmlsoap.org/soap/encoding/">
              <SOAP-ENV:Body>
                <ns1:GetCurrentlyPlaying>
                  <GetCover xsi:type="xsd:boolean">false</GetCover>
                </ns1:GetCurrentlyPlaying>
              </SOAP-ENV:Body>
            </SOAP-ENV:Envelope>
        """.trimIndent()

        val request = Request.Builder()
            .url(url)
            .post(envelope.toRequestBody(mediaType))
            .header("SOAPAction", "http://24seven.fm/FM24seven.wsdl/GetCurrentlyPlaying")
            .build()

        client.newCall(request).execute().use { response ->
            val bytes = response.body.bytes()
            println("Response code: ${response.code}, Byte count: ${bytes.size}")
            println("Response body:\n${String(bytes, Charsets.UTF_8)}")

            assertTrue(response.isSuccessful)
        }
    }

    @Test
    fun testGetQueueAndPrint() {
        val client = OkHttpClient()
        val url = "http://www.streamingsoundtracks.com/soap/FM24seven.php"
        val mediaType = "text/xml; charset=utf-8".toMediaType()

        val envelope = """
            <?xml version="1.0" encoding="UTF-8"?>
            <SOAP-ENV:Envelope xmlns:SOAP-ENV="http://schemas.xmlsoap.org/soap/envelope/"
                               xmlns:ns1="http://24seven.fm/FM24seven.wsdl"
                               xmlns:xsi="http://www.w3.org/2001/XMLSchema-instance"
                               xmlns:xsd="http://www.w3.org/2001/XMLSchema"
                               xmlns:SOAP-ENC="http://schemas.xmlsoap.org/soap/encoding/"
                               SOAP-ENV:encodingStyle="http://schemas.xmlsoap.org/soap/encoding/">
              <SOAP-ENV:Body>
                <ns1:GetQueue>
                  <NoOfEntries xsi:type="xsd:int">5</NoOfEntries>
                  <GetCover xsi:type="xsd:boolean">false</GetCover>
                </ns1:GetQueue>
              </SOAP-ENV:Body>
            </SOAP-ENV:Envelope>
        """.trimIndent()

        val request = Request.Builder()
            .url(url)
            .post(envelope.toRequestBody(mediaType))
            .header("SOAPAction", "http://24seven.fm/FM24seven.wsdl/GetQueue")
            .build()

        client.newCall(request).execute().use { response ->
            val bytes = response.body.bytes()
            println("Response code: ${response.code}, Byte count: ${bytes.size}")
            println("Response body:\n${String(bytes, Charsets.UTF_8)}")

            assertTrue(response.isSuccessful)
        }
    }
}