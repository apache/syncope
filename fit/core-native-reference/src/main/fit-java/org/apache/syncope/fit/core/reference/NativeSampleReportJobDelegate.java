/*
 * Licensed to the Apache Software Foundation (ASF) under one
 * or more contributor license agreements.  See the NOTICE file
 * distributed with this work for additional information
 * regarding copyright ownership.  The ASF licenses this file
 * to you under the Apache License, Version 2.0 (the
 * "License"); you may not use this file except in compliance
 * with the License.  You may obtain a copy of the License at
 *
 *   http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing,
 * software distributed under the License is distributed on an
 * "AS IS" BASIS, WITHOUT WARRANTIES OR CONDITIONS OF ANY
 * KIND, either express or implied.  See the License for the
 * specific language governing permissions and limitations
 * under the License.
 */
package org.apache.syncope.fit.core.reference;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.io.OutputStreamWriter;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import org.apache.syncope.common.lib.report.ReportConf;
import org.apache.syncope.core.provisioning.api.job.JobExecutionContext;
import org.apache.syncope.core.provisioning.api.job.JobExecutionException;
import org.apache.syncope.core.provisioning.api.job.report.ReportConfClass;
import org.apache.syncope.core.provisioning.java.job.report.AbstractReportJobDelegate;
import org.springframework.http.MediaType;
import tools.jackson.core.StreamWriteFeature;
import tools.jackson.databind.ObjectWriter;
import tools.jackson.dataformat.csv.CsvMapper;
import tools.jackson.dataformat.csv.CsvSchema;

/**
 * Native FIT equivalent of {@code SampleReportJobDelegate}: the PDF is written without PDFBox/AWT, which cannot
 * initialize the fonts needed by the native image.
 */
@ReportConfClass(SampleReportConf.class)
public class NativeSampleReportJobDelegate extends AbstractReportJobDelegate {

    private SampleReportConf sampleReportConf;

    private static String escapePdfText(final String text) {
        return text.replace("\\", "\\\\").replace("(", "\\(").replace(")", "\\)");
    }

    private void generateSamplePdfContent(final OutputStream os) throws IOException {
        String[] lines = {
            "World War II (often abbreviated to WWII or WW2), also known as the Second World War,",
            "was a global war that lasted from 1939 to 1945, although related conflicts began earlier.",
            "It involved the vast majority of the world's countries-including all of the great powers-",
            "eventually forming two opposing military alliances: the Allies and the Axis."
        };

        StringBuilder content = new StringBuilder("BT\n/F1 12 Tf\n14.5 TL\n25 700 Td\n");
        for (String line : lines) {
            content.append('(').append(escapePdfText(line)).append(") Tj\nT*\n");
        }
        content.append("ET\n");
        byte[] contentBytes = content.toString().getBytes(StandardCharsets.ISO_8859_1);

        ByteArrayOutputStream pdf = new ByteArrayOutputStream();
        Writer writer = new OutputStreamWriter(pdf, StandardCharsets.ISO_8859_1);
        int[] offsets = new int[6];

        writer.write("%PDF-1.4\n");

        offsets[1] = pdf.size();
        writer.write("1 0 obj\n<< /Type /Catalog /Pages 2 0 R >>\nendobj\n");

        offsets[2] = pdf.size();
        writer.write("2 0 obj\n<< /Type /Pages /Kids [3 0 R] /Count 1 >>\nendobj\n");

        offsets[3] = pdf.size();
        writer.write("3 0 obj\n<< /Type /Page /Parent 2 0 R /MediaBox [0 0 612 792] "
                + "/Resources << /Font << /F1 4 0 R >> >> /Contents 5 0 R >>\nendobj\n");

        offsets[4] = pdf.size();
        writer.write("4 0 obj\n<< /Type /Font /Subtype /Type1 /BaseFont /Helvetica-Bold >>\nendobj\n");

        offsets[5] = pdf.size();
        writer.write("5 0 obj\n<< /Length " + contentBytes.length + " >>\nstream\n");
        writer.flush();
        pdf.write(contentBytes);
        writer.write("endstream\nendobj\n");
        writer.flush();

        int xrefOffset = pdf.size();
        writer.write("xref\n0 6\n0000000000 65535 f \n");
        for (int i = 1; i < offsets.length; i++) {
            writer.write("%010d 00000 n \n".formatted(offsets[i]));
        }
        writer.write("trailer\n<< /Size 6 /Root 1 0 R >>\nstartxref\n" + xrefOffset + "\n%%EOF\n");
        writer.flush();

        os.write(pdf.toByteArray());
    }

    private void generateSampleCsvContent(final OutputStream os) throws IOException {
        CsvMapper mapper = CsvMapper.builder().configure(StreamWriteFeature.IGNORE_UNKNOWN, true).build();

        CsvSchema schema = CsvSchema.builder().
                setUseHeader(true).
                addColumn("stringValue").
                addColumn("intValue").
                addColumn("longValue").
                addColumn("floatValue").
                addColumn("doubleValue").
                addColumn("booleanValue").
                addColumn("listValues").
                build();

        ObjectWriter writer = mapper.writerFor(SampleReportConf.class).with(schema);

        writer.writeValues(os).write(sampleReportConf);
    }

    @Override
    public void setConf(final ReportConf conf) {
        if (conf instanceof final SampleReportConf reportConf) {
            sampleReportConf = reportConf;
        } else {
            throw new IllegalArgumentException("Expected " + SampleReportConf.class.getName() + ", got " + conf);
        }
    }

    @Override
    protected String doExecute(
            final OutputStream os,
            final JobExecutionContext context) throws JobExecutionException {

        if (!context.dryRun()) {
            try {
                switch (report.getMimeType()) {
                    case MediaType.APPLICATION_PDF_VALUE:
                        generateSamplePdfContent(os);
                        break;

                    case "text/csv":
                        generateSampleCsvContent(os);
                        break;

                    default:
                }
            } catch (IOException e) {
                throw new JobExecutionException(e);
            }
        }

        return (context.dryRun() ? "DRY " : "") + "RUNNING";
    }
}
