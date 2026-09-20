# Admin Reservation Detail Implementation

The goal is to implement a detailed view for reservations in the Admin role by reusing and adapting the `client_reservation_detail.xml` layout and its corresponding logic.

## Proposed Changes

### [Models] `com.example.hotelgo.model`

#### [MODIFY] [Booking.java](file:///D:/HotelGo/app/src/main/java/com/example/hotelgo/model/Booking.java)
- Add `id` field to allow identification of specific reservations.

---

### [ViewModels] `com.example.hotelgo.admin.viewmodel`

#### [MODIFY] [AdminBookingsViewModel.java](file:///D:/HotelGo/app/src/main/java/com/example/hotelgo/admin/viewmodel/AdminBookingsViewModel.java)
- Assign unique IDs to the mock `Booking` objects.

---

### [Layouts] `res/layout`

#### [NEW] [admin_reservation_detail.xml](file:///D:/HotelGo/app/src/main/res/layout/admin_reservation_detail.xml)
- Replicate `client_reservation_detail.xml` and adapt it for Admin.
- Update labels:
    - Top bar title: "Gestión de Reserva".
    - Contact button: "Contactar con el huésped".
    - Secondary action: "Cancelar reserva (Admin)".

---

### [Fragments] `com.example.hotelgo.admin.fragments`

#### [NEW] [AdminReservationDetailFragment.java](file:///D:/HotelGo/app/src/main/java/com/example/hotelgo/admin/fragments/AdminReservationDetailFragment.java)
- Implement logic to display reservation details.
- Use `ReservationRepository`, `HotelRepository`, and `RoomRepository` to fetch data (mocked).
- Handle navigation back and placeholder actions for contacting guest and canceling.

#### [MODIFY] [BookingsFragment.java](file:///D:/HotelGo/app/src/main/java/com/example/hotelgo/admin/fragments/BookingsFragment.java)
- Update `onBookingClick` to navigate to `adminReservationDetailFragment` passing the booking ID.

---

### [Navigation] `res/navigation`

#### [MODIFY] [nav_graph_admin.xml](file:///D:/HotelGo/app/src/main/res/navigation/nav_graph_admin.xml)
- Add `adminReservationDetailFragment` destination.
- Add action from `adminBookingsFragment` with `reservationId` argument.

---

## Verification Plan

### Manual Verification
- Log in as Admin.
- Navigate to "Reservas".
- Click "Ver detalle" on any reservation.
- Verify that the detail screen appears with adapted labels and data.
- Verify that the back button returns to the list.
