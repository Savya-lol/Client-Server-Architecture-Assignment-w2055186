package com.westminster.smartcampus.api;

import javax.inject.Singleton;

import org.glassfish.hk2.utilities.binding.AbstractBinder;

import com.westminster.smartcampus.store.SmartCampusStore;

public class ApplicationBinder extends AbstractBinder {
    @Override
    protected void configure() {
        bindAsContract(SmartCampusStore.class).in(Singleton.class);
    }
}

