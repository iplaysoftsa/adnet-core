package com.iplayads.adnet

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.key
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.iplayads.adnet.core.AdNetBannerView
import com.iplayads.adnet.core.AdNetInterstitialView
import com.iplayads.adnet.ui.theme.AdnetTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            AdnetTheme {
                var placementId by remember { mutableStateOf("") }
                var requestedPlacementId by remember { mutableStateOf("") }
                var requestKey by remember { mutableStateOf(0) }
                var interstitialPlacementId by remember { mutableStateOf("") }
                var showInterstitial by remember { mutableStateOf(false) }
                var adStatus by remember { mutableStateOf("Enter the slot ID from the developer dashboard.") }
                Scaffold(modifier = Modifier.fillMaxSize()) { innerPadding ->
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding)
                            .padding(24.dp)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text("AdNet Android SDK")
                        Text("Firebase app: com.iplayads.adnet")
                        TextField(
                            value = placementId,
                            onValueChange = { placementId = it },
                            modifier = Modifier.fillMaxWidth(),
                            label = { Text("Unique placement ID") },
                            placeholder = { Text("ADP-ID-1020051-16091-91519") },
                            singleLine = true
                        )
                        Button(onClick = {
                            requestedPlacementId = placementId.trim()
                            requestKey += 1
                            adStatus = if (requestedPlacementId.isEmpty()) {
                                "Enter a placement ID before requesting an ad."
                            } else {
                                "Requesting $requestedPlacementId..."
                            }
                        }) {
                            Text("Load banner")
                        }
                        Button(onClick = {
                            interstitialPlacementId = placementId.trim()
                            showInterstitial = interstitialPlacementId.isNotEmpty()
                            adStatus = if (showInterstitial) {
                                "Loading interstitial $interstitialPlacementId..."
                            } else {
                                "Enter a placement ID before requesting an interstitial."
                            }
                        }) {
                            Text("Load interstitial")
                        }
                        if (showInterstitial) {
                            AndroidView(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 8.dp),
                                factory = { context ->
                                    AdNetInterstitialView(context).apply {
                                        loadAd(interstitialPlacementId)
                                    }
                                },
                                update = { view ->
                                    view.loadAd(interstitialPlacementId)
                                }
                            )
                        }
                        if (requestedPlacementId.isNotEmpty()) {
                            key(requestedPlacementId, requestKey) {
                                AndroidView(
                                    modifier = Modifier.fillMaxWidth(),
                                    factory = { context ->
                                        AdNetBannerView(context).apply {
                                            setAdListener(object : AdNetBannerView.AdListener {
                                                override fun onAdLoaded() {
                                                    adStatus = "Banner loaded."
                                                }

                                                override fun onAdFailedToLoad(message: String) {
                                                    adStatus = message
                                                }

                                                override fun onAdClicked() {
                                                    adStatus = "Advertisement opened."
                                                }
                                            })
                                            loadAd(requestedPlacementId)
                                        }
                                    }
                                )
                            }
                        }
                        Text("Status: $adStatus")
                        Text("Register and approve this package in the iPlay Ads developer/admin dashboards before expecting an ad.")
                    }
                }
            }
        }
    }
}
