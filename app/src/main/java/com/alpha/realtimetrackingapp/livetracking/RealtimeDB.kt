package com.sky.publichelpline.livetracking

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.location.Location
import android.util.Log
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.google.android.gms.location.*
import com.google.android.gms.maps.CameraUpdateFactory
import com.google.android.gms.maps.model.BitmapDescriptorFactory
import com.google.android.gms.maps.model.LatLng
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.*
import com.google.maps.android.compose.*
import kotlinx.coroutines.launch
import java.util.UUID

fun saveUser(user: User) {
    FirebaseDatabase.getInstance()
        .getReference("users")
        .child(user.phone)
        .setValue(user)
}

fun observeUsers(onResult: (List<User>) -> Unit) {
    FirebaseDatabase.getInstance()
        .getReference("users")
        .addValueEventListener(object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                val list = snapshot.children.mapNotNull {
                    it.getValue(User::class.java)
                }
                onResult(list)
            }
            override fun onCancelled(error: DatabaseError) {}
        })
}

fun updateLocation(phone: String, location: Location) {
    FirebaseDatabase.getInstance()
        .getReference("locations")
        .child(phone)
        .setValue(
            mapOf(
                "lat" to location.latitude,
                "lng" to location.longitude
            )
        )
}

fun observeUserLocation(phone: String, onUpdate: (LatLng) -> Unit) {
    FirebaseDatabase.getInstance()
        .getReference("locations")
        .child(phone)
        .addValueEventListener(object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                val lat = snapshot.child("lat").getValue(Double::class.java)
                val lng = snapshot.child("lng").getValue(Double::class.java)
                if (lat != null && lng != null) {
                    onUpdate(LatLng(lat, lng))
                }
            }
            override fun onCancelled(error: DatabaseError) {}
        })
}



@Composable
fun RegisterScreen(onRegistered: (String) -> Unit) {
    var name by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }

    Column(
        modifier = Modifier.fillMaxSize().padding(16.dp),
        verticalArrangement = Arrangement.Center
    ) {
        OutlinedTextField(
            value = name,
            onValueChange = { name = it },
            label = { Text("Name") },
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(Modifier.height(8.dp))

        OutlinedTextField(
            value = phone,
            onValueChange = { phone = it },
            label = { Text("Phone") },
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(Modifier.height(16.dp))

        Button(
            modifier = Modifier.fillMaxWidth(),
            enabled = name.isNotBlank() && phone.isNotBlank(),
            onClick = {
                saveUser(User(name, phone))
                onRegistered(phone)
            }
        ) {
            Text("Register")
        }
    }
}

@Composable
fun SearchUserScreen(
    myPhone: String,
    onUserSelected: (User) -> Unit
) {
    var users by remember { mutableStateOf(emptyList<User>()) }

    LaunchedEffect(Unit) {
        observeUsers { users = it }
    }

    LazyColumn {
        items(users.filter { it.phone != myPhone }) { user ->
            ListItem(
                headlineContent = { Text(user.name) },
                supportingContent = { Text(user.phone) },
                modifier = Modifier.clickable {
                    onUserSelected(user)
                }
            )
        }
    }
}



@SuppressLint("MissingPermission")
@Composable
fun StartMyLocationUpdates(myPhone: String) {
    val context = LocalContext.current
    val fused = LocationServices.getFusedLocationProviderClient(context)

    LaunchedEffect(myPhone) {
        val request = LocationRequest.Builder(
            Priority.PRIORITY_HIGH_ACCURACY,
            3000
        ).build()

        fused.requestLocationUpdates(
            request,
            object : LocationCallback() {
                override fun onLocationResult(result: LocationResult) {
                    result.lastLocation?.let {
                        updateLocation(myPhone, it)
                    }
                }
            },
            context.mainLooper
        )
    }
}



@Composable
fun TwoUserTrackingMap(
    myPhone: String,
    otherPhone: String
) {
    var myLocation by remember { mutableStateOf<LatLng?>(null) }
    var otherLocation by remember { mutableStateOf<LatLng?>(null) }

    val cameraState = rememberCameraPositionState()

    LaunchedEffect(myPhone, otherPhone) {
        observeUserLocation(myPhone) { myLocation = it }
        observeUserLocation(otherPhone) { otherLocation = it }
    }

    GoogleMap(
        modifier = Modifier.fillMaxSize(),
        cameraPositionState = cameraState
    ) {

        myLocation?.let {
            Marker(
                state = MarkerState(it),
                title = "Me",
                icon = BitmapDescriptorFactory
                    .defaultMarker(BitmapDescriptorFactory.HUE_BLUE)
            )
        }

        otherLocation?.let {
            Marker(
                state = MarkerState(it),
                title = "Other User"
            )
        }

        if (myLocation != null && otherLocation != null) {
            Polyline(
                points = listOf(myLocation!!, otherLocation!!),
                color = Color.Red,
                width = 6f
            )
        }
    }

    LaunchedEffect(myLocation, otherLocation) {
        val target = myLocation ?: otherLocation
        target?.let {
            cameraState.animate(
                CameraUpdateFactory.newLatLngZoom(it, 15f)
            )
        }
    }
}





@SuppressLint("MissingPermission")
@Composable
fun LocationUpdater(myPhone: String) {
    val context = LocalContext.current
    val fused = LocationServices
        .getFusedLocationProviderClient(context)

    LaunchedEffect(Unit) {
        val request = LocationRequest.Builder(
            Priority.PRIORITY_HIGH_ACCURACY,
            3000
        ).build()

        fused.requestLocationUpdates(
            request,
            object : LocationCallback() {
                override fun onLocationResult(result: LocationResult) {
                    result.lastLocation?.let {
                        updateLocation(myPhone, it)
                    }
                }
            },
            context.mainLooper
        )
    }
}
