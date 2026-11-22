package com.nt118.petcare.ui.pet;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import com.nt118.petcare.data.model.Pet;
import com.nt118.petcare.data.remote.ApiClient;
import com.nt118.petcare.data.repository.ApiCaller;
import com.nt118.petcare.data.repository.Resource;

import java.util.List;

public class PetsViewModel extends ViewModel {
    private final MutableLiveData<Resource<List<Pet>>> pets = new MutableLiveData<>();

    public LiveData<Resource<List<Pet>>> getPets() {
        return pets;
    }

    public void load() {
        ApiCaller.into(ApiClient.api().getPets(), pets);
    }

    public LiveData<Resource<Pet>> save(Long id, Pet.Request req) {
        return ApiCaller.call(id == null ? ApiClient.api().createPet(req) : ApiClient.api().updatePet(id, req));
    }

    public LiveData<Resource<Void>> delete(long id) {
        return ApiCaller.call(ApiClient.api().deletePet(id));
    }
}
