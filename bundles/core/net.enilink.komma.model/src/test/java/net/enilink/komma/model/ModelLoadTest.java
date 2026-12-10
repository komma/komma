/*******************************************************************************
 * Copyright (c) 2009, 2010 Fraunhofer IWU and others.
 * All rights reserved. This program and the accompanying materials
 * are made available under the terms of the Eclipse Public License v2.0
 * which accompanies this distribution, and is available at
 * https://www.eclipse.org/legal/epl-2.0/
 *
 * Contributors:
 *     Fraunhofer IWU - initial API and implementation
 *******************************************************************************/
package net.enilink.komma.model;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import net.enilink.composition.annotations.ParameterTypes;
import net.enilink.komma.core.IReference;
import net.enilink.komma.core.IStatement;
import net.enilink.komma.core.KommaException;
import net.enilink.komma.core.KommaModule;
import net.enilink.komma.core.URIs;
import net.enilink.komma.model.IModel;
import net.enilink.komma.model.IModelSet;
import net.enilink.komma.model.IModelSetFactory;
import net.enilink.komma.model.MODELS;
import net.enilink.komma.model.ModelPlugin;
import net.enilink.komma.model.ModelSetModule;
import net.enilink.komma.dm.IDataManager;
import net.enilink.komma.em.DelegatingDataManager;
import net.enilink.vocab.komma.KOMMA;

import org.aopalliance.intercept.MethodInvocation;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import com.google.inject.Guice;

public class ModelLoadTest {

    /**
     * Wraps the data managers of {@link IModelSet.Internal#createDataManager()}
     * so that they reject statements for the model {@link #READ_ONLY}.
     */
    public static abstract class ReadOnlyModelSetSupport implements IModelSet.Internal {
        @ParameterTypes({})
        public IDataManager createDataManager(MethodInvocation invocation) throws Throwable {
            IDataManager dm = (IDataManager) invocation.proceed();
            return new DelegatingDataManager() {
                @Override
                public IDataManager getDelegate() {
                    return dm;
                }

                @Override
                public IDataManager add(Iterable<? extends IStatement> statements, IReference... contexts) {
                    for (IReference ctx : contexts) {
                        if (READ_ONLY.equals(ctx)) {
                            throw new KommaException("Adding to " + ctx + " has been denied.");
                        }
                    }
                    return super.add(statements, contexts);
                }
            };
        }
    }

    static final net.enilink.komma.core.URI READ_ONLY = URIs.createURI("test:read-only");

    IModelSet modelSet;

    @Before
    public void beforeTest() throws Exception {
        KommaModule module = ModelPlugin.createModelSetModule(getClass()
            .getClassLoader());
        module.addBehaviour(ReadOnlyModelSetSupport.class);

        IModelSetFactory factory = Guice.createInjector(
            new ModelSetModule(module)).getInstance(IModelSetFactory.class);

        modelSet = factory.createModelSet(MODELS.NAMESPACE_URI
            .appendFragment("MemoryModelSet"));
    }

    @After
    public void afterTest() throws Exception {
        modelSet.dispose();
    }

    @Test
    public void testLoadTurtle() throws Exception {
        IModel model = modelSet.createModel(KOMMA.NAMESPACE_URI.trimFragment());
        Map<Object, Object> options = new HashMap<>();
        options.put(IModel.OPTION_MIME_TYPE, "text/turtle");
        model.load(getClass().getResourceAsStream("/simple-model.ttl"), options);

        List<?> test = model.getManager()
            .createQuery(
                "SELECT DISTINCT ?property WHERE { ?property a owl:ObjectProperty }")
            .getResultList();

        assertEquals("The object properties couldn't be resolved.", 2, test.size());
    }


    @Test
    public void testLoadUsesDataManagerOfModelSet() throws Exception {
        Map<Object, Object> options = new HashMap<>();
        options.put(IModel.OPTION_MIME_TYPE, "text/turtle");
        String data = "<urn:s> <urn:p> <urn:o> .";

        IModel writable = modelSet.createModel(URIs.createURI("test:writable"));
        writable.load(new ByteArrayInputStream(data.getBytes(StandardCharsets.UTF_8)), options);
        assertTrue(writable.getManager().hasMatch(URIs.createURI("urn:s"), null, null));

        IModel readOnly = modelSet.createModel(READ_ONLY);
        try {
            readOnly.load(new ByteArrayInputStream(data.getBytes(StandardCharsets.UTF_8)), options);
            fail("Loading into the read-only model should have been denied.");
        } catch (KommaException e) {
            assertTrue(e.getMessage(), e.getMessage().contains("has been denied"));
        }
        assertFalse(readOnly.getManager().hasMatch(URIs.createURI("urn:s"), null, null));
    }

    @Test
    public void testLoadJsonLd() throws Exception {
        IModel model = modelSet.getModel(URIs.createURI(getClass().getResource("/simple-jsonld.jsonld").toURI().toString()), true);

        List<?> test = model.getManager()
            .createQuery("SELECT DISTINCT ?stage { ?stage a <urn:clamp40:vocab:PressStage> }")
            .getResultList();

        assertEquals("The elements where not found.", 1, test.size());
    }
}
