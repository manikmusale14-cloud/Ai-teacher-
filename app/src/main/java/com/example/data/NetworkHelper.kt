package com.example.data

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import java.io.IOException
import java.net.SocketTimeoutException
import java.net.UnknownHostException

object NetworkHelper {
    fun isInternetAvailable(context: Context): Boolean {
        return try {
            val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
                ?: return true
            val network = cm.activeNetwork ?: return false
            val caps = cm.getNetworkCapabilities(network) ?: return false
            caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
        } catch (_: Exception) {
            true
        }
    }

    fun friendlyErrorMessage(throwable: Throwable, language: SpeakLanguage = SpeakLanguage.MARATHI): String {
        val raw = throwable.message.orEmpty().lowercase()
        val isOffline = throwable is UnknownHostException ||
            throwable is IOException && ("unable to resolve host" in raw || "network" in raw || "failed to connect" in raw)
        val isTimeout = throwable is SocketTimeoutException || "timeout" in raw || "timed out" in raw
        val isQuota = "quota" in raw || "429" in raw || "resource_exhausted" in raw

        return when (language) {
            SpeakLanguage.ENGLISH -> when {
                isOffline -> "No internet connection. Please check Wi-Fi or mobile data and try again."
                isTimeout -> "MY AI TEACHER took too long to reply. Please try again."
                isQuota -> "Too many requests right now. Please wait a minute and try again."
                else -> throwable.localizedMessage ?: "Something went wrong. Please try again."
            }
            SpeakLanguage.HINDI -> when {
                isOffline -> "इंटरनेट कनेक्शन नहीं है। कृपया Wi-Fi या मोबाइल डेटा चालू करके फिर प्रयास करें।"
                isTimeout -> "MY AI TEACHER का जवाब आने में देर हो गई। कृपया फिर से कोशिश करें।"
                isQuota -> "अभी बहुत अनुरोध आ रहे हैं। कृपया एक मिनट बाद फिर प्रयास करें।"
                else -> throwable.localizedMessage ?: "कुछ समस्या आई। कृपया फिर से कोशिश करें।"
            }
            SpeakLanguage.MARATHI -> when {
                isOffline -> "इंटरनेट बंद आहे. कृपया Wi-Fi किंवा मोबाइल डेटा चालू करून पुन्हा प्रयत्न करा."
                isTimeout -> "MY AI TEACHER चे उत्तर मिळायला वेळ लागला. कृपया पुन्हा प्रयत्न करा."
                isQuota -> "सध्या खूप विनंत्या आल्या आहेत. कृपया एक मिनिटाने पुन्हा प्रयत्न करा."
                else -> throwable.localizedMessage ?: "काहीतरी अडचण आली. कृपया पुन्हा प्रयत्न करा."
            }
        }
    }
}
