package com.example.hotelgo.superadmin.fragments;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.navigation.Navigation;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.hotelgo.R;
import com.example.hotelgo.adapter.UserAdapter;
import com.example.hotelgo.data.UserRepository;
import com.example.hotelgo.data.TaxistaAdminRepository;
import com.example.hotelgo.firestore.CuentaDto;
import com.example.hotelgo.firestore.CuentaFirestore;
import com.example.hotelgo.firestore.UsuarioFirestore;
import com.example.hotelgo.network.dto.TaxistaDto;
import com.example.hotelgo.model.User;
import com.example.hotelgo.superadmin.ChipFilter;

import java.util.List;

public class SuperadminUsersFragment extends Fragment {

    // Rol de cada chip, en el mismo orden del layout: Todos, Clientes, Admins, Taxistas
    private static final String[] ROLES = {null, "Cliente", "Admin Hotel", "Taxista"};

    private String rolSeleccionado = null;
    private RecyclerView rvUsers;
    private EditText etSearch;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.superadmin_users, container, false);
    }

    /** Admins y taxistas no traen su uid: se cruza por correo con "cuentas" para poder bajar su foto de perfil de S3. */
    private void vincularFotos() {
        for (String rol : new String[]{CuentaFirestore.ROL_ADMIN, CuentaFirestore.ROL_TAXISTA}) {
            CuentaFirestore.listarPorRol(rol, new CuentaFirestore.OnCuentas() {
                @Override public void onResultado(List<CuentaDto> cuentas) {
                    if (UserRepository.vincularUids(cuentas) && isAdded() && getView() != null) mostrarUsuarios();
                }
                @Override public void onError(Exception e) { /* sin foto: queda el ícono */ }
            });
        }
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        rvUsers = view.findViewById(R.id.rvUsers);
        rvUsers.setLayoutManager(new LinearLayoutManager(requireContext()));
        etSearch = view.findViewById(R.id.etSearch);

        ChipFilter.bindChips(view.findViewById(R.id.layoutFilterChips), indexOf(rolSeleccionado), index -> {
            rolSeleccionado = ROLES[index];
            mostrarUsuarios();
        });
        ChipFilter.bindSearch(etSearch, this::mostrarUsuarios);
        mostrarUsuarios();

        // CRUD - Crear: formulario vacío
        view.findViewById(R.id.fabAddAdmin).setOnClickListener(v ->
                Navigation.findNavController(v).navigate(R.id.action_users_to_adminForm));

        // Clientes reales: cuentas de Firestore con rol cliente
        CuentaFirestore.listarPorRol(CuentaFirestore.ROL_CLIENTE, new CuentaFirestore.OnCuentas() {
            @Override
            public void onResultado(List<CuentaDto> cuentas) {
                UserRepository.syncClientes(cuentas);
                if (isAdded() && getView() != null) mostrarUsuarios();
            }

            @Override
            public void onError(Exception e) {
                if (isAdded()) Toast.makeText(requireContext(),
                        "No se pudieron cargar los clientes. Revisa las reglas de Firestore y tu conexión.",
                        Toast.LENGTH_LONG).show();
            }
        });
        // Taxistas reales: SOLO por la API REST de la web (si no responde, el resto sigue funcionando)
        TaxistaAdminRepository.listar(new TaxistaAdminRepository.OnLista() {
            @Override
            public void onResultado(List<TaxistaDto> taxistas) {
                UserRepository.syncTaxistas(taxistas);
                if (isAdded() && getView() != null) mostrarUsuarios();
            }

            @Override
            public void onError(String mensaje) {
                if (isAdded()) Toast.makeText(requireContext(), mensaje, Toast.LENGTH_LONG).show();
            }
        });

        // CRUD - Leer: get() de los administradores en Firestore (trae también los creados en otro celular)
        UsuarioFirestore.obtenerAdmins(admins -> {
            if (UserRepository.syncAdminsFromFirestore(admins) && isAdded() && getView() != null) {
                mostrarUsuarios();
            }
            vincularFotos();
        });
    }

    private void mostrarUsuarios() {
        // Obtenemos los datos filtrados directamente del Repository
        List<User> usuarios = UserRepository.filter(etSearch.getText().toString(), rolSeleccionado);
        UserAdapter adaptador = new UserAdapter(usuarios, requireContext(), user ->
                Navigation.findNavController(requireView()).navigate(R.id.action_users_to_userDetails,
                        SuperadminUserDetailsFragment.args(user.getId())));
        // Cuando baja una foto se repinta el adaptador que esté activo en ese momento (sin volver al inicio de la lista)
        adaptador.setAlBajarFoto(() -> {
            if (isAdded() && rvUsers.getAdapter() != null) rvUsers.getAdapter().notifyDataSetChanged();
        });
        rvUsers.setAdapter(adaptador);
        ChipFilter.showEmpty(rvUsers, requireView().findViewById(R.id.tvEmpty), usuarios.size(),
                "Ningún usuario coincide con la búsqueda.");
    }

    private static int indexOf(String rol) {
        for (int i = 0; i < ROLES.length; i++) {
            if (ROLES[i] == null ? rol == null : ROLES[i].equals(rol)) return i;
        }
        return 0;
    }
}
