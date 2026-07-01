package com.example.blescanner.ui

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.example.blescanner.databinding.ItemBleDeviceBinding
import com.example.blescanner.model.BleDevice

class BleDeviceAdapter : ListAdapter<BleDevice, BleDeviceAdapter.ViewHolder>(DiffCallback) {

    class ViewHolder(private val binding: ItemBleDeviceBinding) : RecyclerView.ViewHolder(binding.root) {
        fun bind(device: BleDevice) {
            binding.deviceName.text = device.name ?: "Unknown Device"
            binding.deviceAddress.text = device.address
            binding.deviceRssi.text = "RSSI: ${device.rssi} dBm"
            
            if (device.iBeaconData != null) {
                binding.ibeaconContainer.visibility = View.VISIBLE
                binding.ibeaconUuid.text = "UUID: ${device.iBeaconData.uuid}"
                binding.ibeaconMajorMinor.text = "Major: ${device.iBeaconData.major}, Minor: ${device.iBeaconData.minor}"
            } else {
                binding.ibeaconContainer.visibility = View.GONE
            }
        }
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        return ViewHolder(ItemBleDeviceBinding.inflate(LayoutInflater.from(parent.context), parent, false))
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        holder.bind(getItem(position))
    }

    companion object DiffCallback : DiffUtil.ItemCallback<BleDevice>() {
        override fun areItemsTheSame(oldItem: BleDevice, newItem: BleDevice): Boolean {
            return oldItem.address == newItem.address
        }

        override fun areContentsTheSame(oldItem: BleDevice, newItem: BleDevice): Boolean {
            return oldItem == newItem
        }
    }
}
