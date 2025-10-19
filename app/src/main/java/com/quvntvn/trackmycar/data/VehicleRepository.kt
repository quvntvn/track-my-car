package com.quvntvn.trackmycar.data

import android.content.Context
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken

class VehicleRepository(context: Context) {
    private val sharedPreferences = context.getSharedPreferences("TrackMyCarPrefs", Context.MODE_PRIVATE)
    private val gson = Gson()

    fun saveVehicles(vehicles: List<Vehicle>) {
        val json = gson.toJson(vehicles)
        sharedPreferences.edit().putString("vehicles_list", json).apply()
    }

    fun loadVehicles(): MutableList<Vehicle> {
        val json = sharedPreferences.getString("vehicles_list", null)
        return if (json != null) {
            val type = object : TypeToken<MutableList<Vehicle>>() {}.type
            gson.fromJson(json, type)
        } else {
            mutableListOf()
        }
    }
}
