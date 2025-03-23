package com.example.alarmclock

import android.os.Parcel
import android.os.Parcelable

data class Alarm(val id: Int, val name: String, val hour: Int, val minute: Int) : Parcelable {

    constructor(parcel: Parcel) : this(
        parcel.readInt(),            // อ่าน id
        parcel.readString() ?: "",   // อ่าน name
        parcel.readInt(),            // อ่าน hour
        parcel.readInt()             // อ่าน minute
    )

    override fun writeToParcel(parcel: Parcel, flags: Int) {
        parcel.writeInt(id)          // เขียน id
        parcel.writeString(name)     // เขียน name
        parcel.writeInt(hour)        // เขียน hour
        parcel.writeInt(minute)      // เขียน minute
    }

    override fun describeContents(): Int {
        return 0
    }

    companion object CREATOR : Parcelable.Creator<Alarm> {
        override fun createFromParcel(parcel: Parcel): Alarm {
            return Alarm(parcel)
        }

        override fun newArray(size: Int): Array<Alarm?> {
            return arrayOfNulls(size)
        }
    }
}
