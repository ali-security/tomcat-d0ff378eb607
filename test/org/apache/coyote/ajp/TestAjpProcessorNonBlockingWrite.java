/*
 *  Licensed to the Apache Software Foundation (ASF) under one or more
 *  contributor license agreements.  See the NOTICE file distributed with
 *  this work for additional information regarding copyright ownership.
 *  The ASF licenses this file to You under the Apache License, Version 2.0
 *  (the "License"); you may not use this file except in compliance with
 *  the License.  You may obtain a copy of the License at
 *
 *      http://www.apache.org/licenses/LICENSE-2.0
 *
 *  Unless required by applicable law or agreed to in writing, software
 *  distributed under the License is distributed on an "AS IS" BASIS,
 *  WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 *  See the License for the specific language governing permissions and
 *  limitations under the License.
 */
package org.apache.coyote.ajp;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.channels.CompletionHandler;
import java.util.Arrays;
import java.util.concurrent.Semaphore;
import java.util.concurrent.TimeUnit;

import org.junit.Assert;
import org.junit.Test;

import org.apache.tomcat.util.net.ApplicationBufferHandler;
import org.apache.tomcat.util.net.NioChannel;
import org.apache.tomcat.util.net.NioEndpoint;
import org.apache.tomcat.util.net.SSLSupport;
import org.apache.tomcat.util.net.SendfileDataBase;
import org.apache.tomcat.util.net.SendfileState;
import org.apache.tomcat.util.net.SocketBufferHandler;
import org.apache.tomcat.util.net.SocketWrapperBase;

/**
 * Checks that AJP control messages (flush, end response) are never written
 * ahead of response body data still held in the non-blocking write buffer.
 */
public class TestAjpProcessorNonBlockingWrite {

    private static final byte[] BODY = "PENDING-RESPONSE-BODY".getBytes();


    @Test
    public void testFlushWritesPendingBodyFirst() throws Exception {
        TesterSocketWrapper wrapper = new TesterSocketWrapper();
        TesterAjpProcessor processor = new TesterAjpProcessor(wrapper);
        wrapper.addPendingNonBlockingData(BODY);

        processor.flush();

        assertBodyWrittenFirst(wrapper.getWritten());
    }


    @Test
    public void testFinishResponseWritesPendingBodyFirst() throws Exception {
        TesterSocketWrapper wrapper = new TesterSocketWrapper();
        TesterAjpProcessor processor = new TesterAjpProcessor(wrapper);
        wrapper.addPendingNonBlockingData(BODY);

        processor.finishResponse();

        assertBodyWrittenFirst(wrapper.getWritten());
    }


    private static void assertBodyWrittenFirst(byte[] written) {
        Assert.assertTrue("Nothing written", written.length > BODY.length);
        Assert.assertArrayEquals(BODY, Arrays.copyOfRange(written, 0, BODY.length));
    }


    private static class TesterAjpProcessor extends AjpProcessor {

        TesterAjpProcessor(SocketWrapperBase<?> wrapper) {
            super(Constants.MAX_PACKET_SIZE, new NioEndpoint());
            setSocketWrapper(wrapper);
        }
    }


    private static class TesterSocketWrapper extends SocketWrapperBase<NioChannel> {

        private final ByteArrayOutputStream written = new ByteArrayOutputStream();

        TesterSocketWrapper() {
            super(null, new NioEndpoint());
            socketBufferHandler = new SocketBufferHandler(1024, 1024, false);
        }

        void addPendingNonBlockingData(byte[] data) {
            nonBlockingWriteBuffer.add(ByteBuffer.wrap(data));
        }

        byte[] getWritten() {
            return written.toByteArray();
        }

        @Override
        protected void doWrite(boolean block, ByteBuffer from) throws IOException {
            while (from.hasRemaining()) {
                written.write(from.get());
            }
        }

        @Override
        protected boolean flushNonBlocking() throws IOException {
            return false;
        }

        @Override
        protected void populateRemoteHost() {
        }

        @Override
        protected void populateRemoteAddr() {
        }

        @Override
        protected void populateRemotePort() {
        }

        @Override
        protected void populateLocalName() {
        }

        @Override
        protected void populateLocalAddr() {
        }

        @Override
        protected void populateLocalPort() {
        }

        @Override
        public int read(boolean block, byte[] b, int off, int len) throws IOException {
            return -1;
        }

        @Override
        public int read(boolean block, ByteBuffer to) throws IOException {
            return -1;
        }

        @Override
        public boolean isReadyForRead() throws IOException {
            return false;
        }

        @Override
        public void setAppReadBufHandler(ApplicationBufferHandler handler) {
        }

        @Override
        protected void doClose() {
        }

        @Override
        public void registerReadInterest() {
        }

        @Override
        public void registerWriteInterest() {
        }

        @Override
        public SendfileDataBase createSendfileData(String filename, long pos, long length) {
            return null;
        }

        @Override
        public SendfileState processSendfile(SendfileDataBase sendfileData) {
            return null;
        }

        @Override
        public void doClientAuth(SSLSupport sslSupport) throws IOException {
        }

        @Override
        public SSLSupport getSslSupport(String clientCertProvider) {
            return null;
        }

        @Override
        protected <A> OperationState<A> newOperationState(boolean read, ByteBuffer[] buffers, int offset,
                int length, BlockingMode block, long timeout, TimeUnit unit, A attachment, CompletionCheck check,
                CompletionHandler<Long, ? super A> handler, Semaphore semaphore,
                VectoredIOCompletionHandler<A> completion) {
            return null;
        }
    }
}
