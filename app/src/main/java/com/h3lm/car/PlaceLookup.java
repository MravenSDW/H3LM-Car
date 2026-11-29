package com.h3lm.car;

import android.content.Context;
import com.google.android.libraries.places.api.Places;
import com.google.android.libraries.places.api.model.AutocompletePrediction;
import com.google.android.libraries.places.api.model.AutocompleteSessionToken;
import com.google.android.libraries.places.api.model.Place;
import com.google.android.libraries.places.api.net.FindAutocompletePredictionsRequest;
import com.google.android.libraries.places.api.net.FetchPlaceRequest;
import com.google.android.libraries.places.api.net.PlacesClient;
import java.util.*;
import java.util.function.Consumer;

/** Official Places (New), using the already owner-configured Android API key. */
final class PlaceLookup {
    private final PlacesClient client; private AutocompleteSessionToken token=AutocompleteSessionToken.newInstance();
    PlaceLookup(Context context,String key){if(!Places.isInitialized())Places.initializeWithNewPlacesApiEnabled(context.getApplicationContext(),key);client=Places.createClient(context);}
    static final class Result {final String id,name,address;Result(String id,String name,String address){this.id=id;this.name=name;this.address=address;}}
    void search(String query,Consumer<List<Result>> success,Runnable failed){
        client.findAutocompletePredictions(FindAutocompletePredictionsRequest.builder().setQuery(query).setSessionToken(token).build()).addOnSuccessListener(response->{List<Result> out=new ArrayList<>();for(AutocompletePrediction p:response.getAutocompletePredictions())out.add(new Result(p.getPlaceId(),p.getPrimaryText(null).toString(),p.getSecondaryText(null).toString()));success.accept(out);}).addOnFailureListener(e->failed.run());
    }
    void resolve(Result result,Consumer<double[]> success,Runnable failed){AutocompleteSessionToken current=token;token=AutocompleteSessionToken.newInstance();client.fetchPlace(FetchPlaceRequest.builder(result.id,Collections.singletonList(Place.Field.LOCATION)).setSessionToken(current).build()).addOnSuccessListener(response->{com.google.android.gms.maps.model.LatLng p=response.getPlace().getLocation();if(p!=null)success.accept(new double[]{p.latitude,p.longitude});else failed.run();}).addOnFailureListener(e->failed.run());}
}
