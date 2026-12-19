package com.airtribe.meditrack.interfaces;

public interface Searchable<T>{
    boolean matches (String query);

    default boolean matchesIgnoreCase (String source , String query){

        if(source == null || query == null){
            return false;
        }

        return source.toLowerCase().contains(query.trim().toLowerCase());
    }
}

