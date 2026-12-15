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
package org.apache.syncope.core.fluxnova.support;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Line2D;
import java.awt.geom.Path2D;
import java.awt.geom.Rectangle2D;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import javax.imageio.ImageIO;
import org.finos.fluxnova.bpm.model.bpmn.Bpmn;
import org.finos.fluxnova.bpm.model.bpmn.BpmnModelInstance;
import org.finos.fluxnova.bpm.model.bpmn.instance.Activity;
import org.finos.fluxnova.bpm.model.bpmn.instance.BaseElement;
import org.finos.fluxnova.bpm.model.bpmn.instance.Event;
import org.finos.fluxnova.bpm.model.bpmn.instance.FlowElement;
import org.finos.fluxnova.bpm.model.bpmn.instance.Gateway;
import org.finos.fluxnova.bpm.model.bpmn.instance.bpmndi.BpmnEdge;
import org.finos.fluxnova.bpm.model.bpmn.instance.bpmndi.BpmnShape;
import org.finos.fluxnova.bpm.model.bpmn.instance.dc.Bounds;
import org.finos.fluxnova.bpm.model.bpmn.instance.di.Waypoint;

/**
 * Renders a BPMN process definition to PNG using the BPMN DI information stored in the definition itself.
 * <p>
 * Unlike Flowable, Fluxnova does not generate a diagram resource when deploying a process definition, so
 * {@code RepositoryService#getProcessDiagram} returns {@code null} unless a diagram resource was explicitly
 * deployed; this renderer provides the missing diagram for the Console's view action.
 */
public final class FluxnovaDiagramRenderer {

    private static final double MARGIN = 20;

    private static final int MAX_DIMENSION = 4096;

    private static final Color STROKE_COLOR = new Color(0x34, 0x34, 0x34);

    private static final Color FILL_COLOR = Color.WHITE;

    private static final Color TEXT_COLOR = Color.BLACK;

    private static final Font LABEL_FONT = new Font(Font.SANS_SERIF, Font.PLAIN, 12);

    public static void render(final InputStream definition, final OutputStream output) throws IOException {
        BpmnModelInstance model = Bpmn.readModelFromStream(definition);

        Collection<BpmnShape> shapes = model.getModelElementsByType(BpmnShape.class);
        Collection<BpmnEdge> edges = model.getModelElementsByType(BpmnEdge.class);
        if (shapes.isEmpty()) {
            throw new IllegalArgumentException("No BPMN DI diagram found in process definition");
        }

        double minX = Double.MAX_VALUE;
        double minY = Double.MAX_VALUE;
        double maxX = -Double.MAX_VALUE;
        double maxY = -Double.MAX_VALUE;

        List<BpmnShape> drawableShapes = new ArrayList<>();
        for (BpmnShape shape : shapes) {
            Bounds bounds = shape.getBounds();
            if (bounds == null || bounds.getX() == null || bounds.getY() == null
                    || bounds.getWidth() == null || bounds.getHeight() == null) {
                continue;
            }
            drawableShapes.add(shape);
            minX = Math.min(minX, bounds.getX());
            minY = Math.min(minY, bounds.getY());
            maxX = Math.max(maxX, bounds.getX() + bounds.getWidth());
            maxY = Math.max(maxY, bounds.getY() + bounds.getHeight());
        }

        for (BpmnEdge edge : edges) {
            for (Waypoint waypoint : edge.getWaypoints()) {
                minX = Math.min(minX, waypoint.getX());
                minY = Math.min(minY, waypoint.getY());
                maxX = Math.max(maxX, waypoint.getX());
                maxY = Math.max(maxY, waypoint.getY());
            }
        }

        if (drawableShapes.isEmpty()) {
            throw new IllegalArgumentException("No drawable BPMN DI shapes found in process definition");
        }

        double diagramWidth = Math.max(1, maxX - minX + 2 * MARGIN);
        double diagramHeight = Math.max(1, maxY - minY + 2 * MARGIN);
        double scale = Math.min(1, Math.min(MAX_DIMENSION / diagramWidth, MAX_DIMENSION / diagramHeight));

        int width = (int) Math.ceil(diagramWidth * scale);
        int height = (int) Math.ceil(diagramHeight * scale);

        BufferedImage image = new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB);
        Graphics2D graphics = image.createGraphics();
        try {
            graphics.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            graphics.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING,
                    RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            graphics.setColor(Color.WHITE);
            graphics.fillRect(0, 0, width, height);
            graphics.scale(scale, scale);
            graphics.translate(-minX + MARGIN, -minY + MARGIN);

            graphics.setColor(STROKE_COLOR);
            graphics.setStroke(new BasicStroke(1.2f));
            for (BpmnEdge edge : edges) {
                drawEdge(graphics, edge);
            }

            graphics.setFont(LABEL_FONT);
            for (BpmnShape shape : drawableShapes) {
                drawShape(graphics, shape);
            }
        } finally {
            graphics.dispose();
        }

        ImageIO.write(image, "png", output);
    }

    private static void drawEdge(final Graphics2D graphics, final BpmnEdge edge) {
        List<Waypoint> waypoints = new ArrayList<>(edge.getWaypoints());
        if (waypoints.size() < 2) {
            return;
        }

        for (int i = 1; i < waypoints.size(); i++) {
            Waypoint previous = waypoints.get(i - 1);
            Waypoint current = waypoints.get(i);
            graphics.draw(new Line2D.Double(previous.getX(), previous.getY(), current.getX(), current.getY()));
        }

        Waypoint beforeLast = waypoints.get(waypoints.size() - 2);
        Waypoint last = waypoints.getLast();
        double angle = Math.atan2(last.getY() - beforeLast.getY(), last.getX() - beforeLast.getX());
        double arrowLength = 8;
        double arrowAngle = Math.PI / 7;
        Path2D arrow = new Path2D.Double();
        arrow.moveTo(last.getX(), last.getY());
        arrow.lineTo(last.getX() - arrowLength * Math.cos(angle - arrowAngle),
                last.getY() - arrowLength * Math.sin(angle - arrowAngle));
        arrow.lineTo(last.getX() - arrowLength * Math.cos(angle + arrowAngle),
                last.getY() - arrowLength * Math.sin(angle + arrowAngle));
        arrow.closePath();
        graphics.fill(arrow);
    }

    private static void drawShape(final Graphics2D graphics, final BpmnShape shape) {
        Bounds bounds = shape.getBounds();
        double x = bounds.getX();
        double y = bounds.getY();
        double width = bounds.getWidth();
        double height = bounds.getHeight();
        BaseElement element = shape.getBpmnElement();

        java.awt.Shape shapeToDraw;
        boolean labelBelow = false;
        if (element instanceof Event) {
            shapeToDraw = new Ellipse2D.Double(x, y, width, height);
            labelBelow = true;
        } else if (element instanceof Gateway) {
            Path2D diamond = new Path2D.Double();
            diamond.moveTo(x + width / 2, y);
            diamond.lineTo(x + width, y + height / 2);
            diamond.lineTo(x + width / 2, y + height);
            diamond.lineTo(x, y + height / 2);
            diamond.closePath();
            shapeToDraw = diamond;
            labelBelow = true;
        } else if (element instanceof Activity) {
            shapeToDraw = new RoundRectangle2D.Double(x, y, width, height, 12, 12);
        } else {
            shapeToDraw = new Rectangle2D.Double(x, y, width, height);
        }

        graphics.setColor(FILL_COLOR);
        graphics.fill(shapeToDraw);
        graphics.setColor(STROKE_COLOR);
        graphics.draw(shapeToDraw);

        String label = element instanceof FlowElement flowElement ? flowElement.getName() : null;
        if (label == null || label.isBlank()) {
            return;
        }

        graphics.setColor(TEXT_COLOR);
        FontMetrics metrics = graphics.getFontMetrics();
        int textWidth = metrics.stringWidth(label);
        float textX = (float) (x + Math.max(0, (width - textWidth) / 2));
        float textY = labelBelow
                ? (float) (y + height + metrics.getAscent() + 2)
                : (float) (y + (height + metrics.getAscent() - metrics.getDescent()) / 2);
        graphics.drawString(label, textX, textY);
    }

    private FluxnovaDiagramRenderer() {
        // private constructor for static utility class
    }
}
