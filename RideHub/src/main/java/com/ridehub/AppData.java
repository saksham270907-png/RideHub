package com.ridehub;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

public class AppData implements Serializable
{
    private static final long serialVersionUID = 1L;
    final List<User> users = new ArrayList<>();
    final List<Ride> rides = new ArrayList<>();
    final List<Booking> bookings = new ArrayList<>();
    int nextUserId = 1;
    int nextRideId = 1;
    int nextBookingId = 1;
}