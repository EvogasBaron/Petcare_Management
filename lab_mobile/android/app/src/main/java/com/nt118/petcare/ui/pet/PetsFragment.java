package com.nt118.petcare.ui.pet;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.nt118.petcare.R;
import com.nt118.petcare.data.repository.Resource;
import com.nt118.petcare.databinding.FragmentListBinding;

/** Danh sách thú cưng của tôi. Bấm vào để sửa, bấm + để thêm. */
public class PetsFragment extends Fragment {
    private FragmentListBinding b;
    private PetsViewModel vm;
    private PetAdapter adapter;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle state) {
        b = FragmentListBinding.inflate(inflater, container, false);
        return b.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle state) {
        vm = new ViewModelProvider(this).get(PetsViewModel.class);
        adapter = new PetAdapter(pet -> startActivity(
                new Intent(requireContext(), PetEditActivity.class).putExtra(PetEditActivity.EXTRA_PET, pet)));
        b.recycler.setLayoutManager(new LinearLayoutManager(requireContext()));
        b.recycler.setAdapter(adapter);

        b.fab.setVisibility(View.VISIBLE);
        b.fab.setOnClickListener(v -> startActivity(new Intent(requireContext(), PetEditActivity.class)));
        b.swipe.setOnRefreshListener(vm::load);

        vm.getPets().observe(getViewLifecycleOwner(), res -> {
            b.swipe.setRefreshing(res.status == Resource.Status.LOADING);
            if (res.status == Resource.Status.SUCCESS) {
                adapter.submit(res.data);
                boolean empty = res.data == null || res.data.isEmpty();
                b.tvEmpty.setText(R.string.empty_pets);
                b.tvEmpty.setVisibility(empty ? View.VISIBLE : View.GONE);
            } else if (res.status == Resource.Status.ERROR) {
                b.tvEmpty.setText(res.message);
                b.tvEmpty.setVisibility(View.VISIBLE);
            }
        });
    }

    @Override
    public void onResume() {
        super.onResume();
        vm.load(); // tải lại sau khi quay về từ màn thêm/sửa
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        b = null;
    }
}
