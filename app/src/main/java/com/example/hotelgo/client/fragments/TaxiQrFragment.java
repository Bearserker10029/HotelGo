package com.example.hotelgo.client.fragments;

import android.graphics.Bitmap;
import android.graphics.Color;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.navigation.NavController;
import androidx.navigation.fragment.NavHostFragment;

import com.example.hotelgo.R;
import com.example.hotelgo.util.ImageLoader;
import com.example.hotelgo.client.viewmodel.ClientTaxiViewModel;
import com.example.hotelgo.model.TaxiService;
import com.google.zxing.BarcodeFormat;
import com.google.zxing.WriterException;
import com.google.zxing.common.BitMatrix;
import com.google.zxing.qrcode.QRCodeWriter;

/** QR que el hotel envía al cliente; el taxista lo escanea al llegar para registrar FINALIZADO. */
public class TaxiQrFragment extends Fragment {

    private static final int QR_SIZE_PX = 600;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                              @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.client_taxi_qr, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        NavController nav = NavHostFragment.findNavController(this);
        view.findViewById(R.id.btnBack).setOnClickListener(v -> nav.navigateUp());

        ClientTaxiViewModel viewModel = new ViewModelProvider(requireActivity()).get(ClientTaxiViewModel.class);
        TaxiService initial = viewModel.getService().getValue();
        if (initial == null) {
            nav.navigateUp();
            return;
        }
        bindStatic(view, initial);

        viewModel.getService().observe(getViewLifecycleOwner(), service -> {
            if (service == null) return;
            String status = service.getStatus();
            boolean waitingScan = TaxiService.EN_TRASLADO.equals(status);

            view.findViewById(R.id.progressQr).setVisibility(waitingScan ? View.VISIBLE : View.GONE);
            ((TextView) view.findViewById(R.id.tvQrStatus)).setText(waitingScan
                    ? "Esperando que el taxista escanee tu código…"
                    : "Estado: " + status);

            if (TaxiService.FINALIZADO.equals(status)
                    && nav.getCurrentDestination() != null
                    && nav.getCurrentDestination().getId() == R.id.taxiQrFragment) {
                nav.navigate(R.id.action_taxiQrFragment_to_rateDriverFragment);
            }
        });
    }

    private void bindStatic(View view, TaxiService service) {
        // El mismo código HG-… que ve el hotel y el taxista (y la web): es la referencia del servicio. El QR de abajo
        // es otro código, secreto: solo lo tiene el cliente y se lo muestra al taxista al llegar
        ((TextView) view.findViewById(R.id.tvQrHotel)).setText("Servicio " + service.getCode()
                + " · enviado por " + service.getHotel().getName());
        // El taxista escanea ESTE código (lo emite el servidor) y el servidor valida que coincida al finalizar
        String qr = service.getQrCode() != null ? service.getQrCode() : service.getCode();
        ((TextView) view.findViewById(R.id.tvQrCode)).setText(qr);
        ((ImageView) view.findViewById(R.id.imgQr)).setImageBitmap(generateQr(qr));

        if (service.hasDriver()) {
            ImageView photo = (ImageView) view.findViewById(R.id.imgQrDriver);
            if (service.getDriverPhotoRes() != 0) {
                photo.setImageResource(service.getDriverPhotoRes());
            } else {
                ImageLoader.load(photo, service.getDriverPhotoUrl(), R.drawable.ic_person);
            }
            ((TextView) view.findViewById(R.id.tvQrDriver)).setText(service.getDriverName());
            ((TextView) view.findViewById(R.id.tvQrVehicle)).setText(service.getVehicle() + " • " + service.getPlate());
        }
    }

    @Nullable
    private static Bitmap generateQr(String content) {
        try {
            BitMatrix matrix = new QRCodeWriter().encode(content, BarcodeFormat.QR_CODE, QR_SIZE_PX, QR_SIZE_PX);
            int width = matrix.getWidth();
            int height = matrix.getHeight();
            int[] pixels = new int[width * height];
            for (int y = 0; y < height; y++) {
                for (int x = 0; x < width; x++) {
                    pixels[y * width + x] = matrix.get(x, y) ? Color.BLACK : Color.WHITE;
                }
            }
            return Bitmap.createBitmap(pixels, width, height, Bitmap.Config.ARGB_8888);
        } catch (WriterException e) {
            return null;
        }
    }
}
