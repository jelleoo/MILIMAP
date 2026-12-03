package com.example.milipercent

import android.Manifest
import android.content.pm.PackageManager
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.getValue
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Modifier
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.milipercent.data.BenefitRepository
import com.example.milipercent.data.account.PasswordHasher
import com.example.milipercent.data.account.RoomAccountRepository
import com.example.milipercent.data.admin.RoomAdminBenefitRepository
import com.example.milipercent.data.favorite.RoomFavoriteRepository
import com.example.milipercent.data.local.BenefitDatabase
import com.example.milipercent.data.local.RoomBenefitLocalDataSource
import com.example.milipercent.data.seed.AssetJsonSource
import com.example.milipercent.data.seed.BundledSeedSynchronizer
import com.example.milipercent.data.session.SessionStore
import com.example.milipercent.data.sync.BenefitSyncPreferences
import com.example.milipercent.location.AndroidLocationDataSource
import com.example.milipercent.data.social.CloudSessionStore
import com.example.milipercent.data.social.SocialLocalDataSource
import com.example.milipercent.data.social.SocialRepository
import com.example.milipercent.data.social.SupabaseClient
import com.example.milipercent.data.social.SupabaseConfig
import com.example.milipercent.data.social.SupabaseHttpTransport
import com.example.milipercent.ui.social.ExpandedMiliSpotRoot
import com.example.milipercent.ui.social.SocialViewModel
import com.example.milipercent.network.BenefitApiClient
import com.example.milipercent.network.BenefitXmlParser
import com.example.milipercent.ui.MiliSpotViewModel
import com.example.milipercent.ui.MilitaryBenefitTheme

class MainActivity : ComponentActivity() {
    private val database by lazy { BenefitDatabase.getInstance(applicationContext) }
    private val localDataSource by lazy { RoomBenefitLocalDataSource(database.benefitDao()) }
    private val benefitRepository by lazy {
        BenefitRepository(
            apiClient = BenefitApiClient(BuildConfig.MMA_API_URL, BuildConfig.MMA_SERVICE_KEY, BenefitXmlParser()),
            localDataSource = localDataSource,
        )
    }
    private val locationDataSource by lazy { AndroidLocationDataSource(applicationContext) }
    private var locationTrackingRequested = false
    private val socialRepository by lazy {
        val config = SupabaseConfig(BuildConfig.SUPABASE_URL, BuildConfig.SUPABASE_PUBLISHABLE_KEY)
        SocialRepository(SupabaseClient(config, SupabaseHttpTransport(config)), SocialLocalDataSource(database), CloudSessionStore(applicationContext))
    }
    private val socialViewModel: SocialViewModel by viewModels { SocialViewModel.Factory(socialRepository) }

    private val viewModel: MiliSpotViewModel by viewModels {
        MiliSpotViewModel.Factory(
            benefitRepository = benefitRepository,
            accountRepository = RoomAccountRepository(database, PasswordHasher()),
            favoriteRepository = RoomFavoriteRepository(database),
            adminRepository = RoomAdminBenefitRepository(database),
            seedSynchronizer = BundledSeedSynchronizer(
                database = database,
                manifestSource = AssetJsonSource(applicationContext, "benefits.seed.manifest.json"),
                legacySeedSource = AssetJsonSource(applicationContext, "benefits.seed.json"),
                manualSeedSource = AssetJsonSource(applicationContext, "manual_benefits_seed.json"),
            ),
            sessionStore = SessionStore(applicationContext),
            mmaConfigured = BuildConfig.MMA_API_URL.isNotBlank() && BuildConfig.MMA_SERVICE_KEY.isNotBlank(),
            syncPreferences = BenefitSyncPreferences(applicationContext),
        )
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        locationTrackingRequested =
            savedInstanceState?.getBoolean(KEY_LOCATION_TRACKING_REQUESTED, false) ?: false
        setContent {
            val state by viewModel.uiState.collectAsStateWithLifecycle()
            val shared by socialViewModel.state.collectAsStateWithLifecycle()
            val locationPermissionLauncher = rememberLauncherForActivityResult(
                ActivityResultContracts.RequestMultiplePermissions(),
            ) { permissions ->
                if (permissions.values.any { it }) {
                    locationTrackingRequested = true
                    viewModel.startLocationTracking(locationDataSource, restart = true)
                } else {
                    viewModel.locationPermissionDenied()
                }
            }
            LaunchedEffect(Unit) {
                val preferences = getSharedPreferences("location_onboarding", MODE_PRIVATE)
                if (hasLocationPermission()) {
                    locationTrackingRequested = true
                    viewModel.requestCurrentLocationFocus()
                    viewModel.startLocationTracking(locationDataSource)
                } else if (!preferences.getBoolean("asked", false)) {
                    preferences.edit().putBoolean("asked", true).apply()
                    viewModel.requestCurrentLocationFocus()
                    locationPermissionLauncher.launch(LOCATION_PERMISSIONS)
                }
            }
            MilitaryBenefitTheme {
                Surface(modifier = Modifier.fillMaxSize()) {
                    ExpandedMiliSpotRoot(
                        core = state,
                        shared = shared,
                        vm = viewModel,
                        social = socialViewModel,
                        onCurrentLocation = {
                            viewModel.requestCurrentLocationFocus()
                            if (hasLocationPermission()) {
                                locationTrackingRequested = true
                                viewModel.startLocationTracking(locationDataSource, restart = true)
                            } else {
                                locationPermissionLauncher.launch(LOCATION_PERMISSIONS)
                            }
                        },
                    )
                }
            }
        }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putBoolean(KEY_LOCATION_TRACKING_REQUESTED, locationTrackingRequested)
    }

    override fun onStart() {
        super.onStart()
        if (locationTrackingRequested && hasLocationPermission()) {
            viewModel.startLocationTracking(locationDataSource)
        }
    }

    override fun onStop() {
        viewModel.stopLocationTracking()
        super.onStop()
    }

    private fun hasLocationPermission(): Boolean = LOCATION_PERMISSIONS.any { permission ->
        ContextCompat.checkSelfPermission(this, permission) == PackageManager.PERMISSION_GRANTED
    }

    private companion object {
        const val KEY_LOCATION_TRACKING_REQUESTED = "location_tracking_requested"
        val LOCATION_PERMISSIONS = arrayOf(
            Manifest.permission.ACCESS_FINE_LOCATION,
            Manifest.permission.ACCESS_COARSE_LOCATION,
        )
    }
}
