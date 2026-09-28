package com.example.hotelgo.data;

import com.example.hotelgo.R;
import com.example.hotelgo.model.PaymentMethod;

import java.util.ArrayList;
import java.util.List;

public class PaymentRepository {
    public static List<PaymentMethod> getMethods() {
        List<PaymentMethod> methods = new ArrayList<>();
        methods.add(new PaymentMethod(1, "Visa", "•••• 4242", R.drawable.ic_credit_card));
        methods.add(new PaymentMethod(2, "Mastercard", "•••• 5555", R.drawable.ic_credit_card));
        methods.add(new PaymentMethod(3, "American Express", "•••• 1009", R.drawable.ic_credit_card));
        return methods;
    }
}
