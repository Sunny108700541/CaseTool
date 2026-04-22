package com.casetool.view;

import com.casetool.model.Module;
import com.casetool.model.ShapeType;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;

public class ModuleEditDialog extends JDialog {
    private boolean confirmed = false;
    private final JTextField nameField;
    private final JTextArea textArea;
    private final JComboBox<ShapeType> shapeBox;
    private final JCheckBox libraryCheck;

    public ModuleEditDialog(Frame parent, Module module) {
        super(parent, "Edit Module", true);
        setLayout(new BorderLayout(10, 10));
        getRootPane().setBorder(new EmptyBorder(12, 16, 12, 16));

        // Form
        JPanel form = new JPanel(new GridBagLayout());
        GridBagConstraints c = new GridBagConstraints();
        c.insets = new Insets(5, 5, 5, 5);
        c.anchor = GridBagConstraints.WEST;

        c.gridx = 0; c.gridy = 0;
        form.add(new JLabel("Name:"), c);
        c.gridx = 1; c.fill = GridBagConstraints.HORIZONTAL; c.weightx = 1;
        nameField = new JTextField(module.getName(), 20);
        form.add(nameField, c);

        c.gridx = 0; c.gridy = 1; c.fill = GridBagConstraints.NONE; c.weightx = 0;
        form.add(new JLabel("Shape:"), c);
        c.gridx = 1; c.fill = GridBagConstraints.HORIZONTAL;
        shapeBox = new JComboBox<>(ShapeType.values());
        shapeBox.setSelectedItem(module.getShape());
        form.add(shapeBox, c);

        c.gridx = 0; c.gridy = 2; c.fill = GridBagConstraints.NONE; c.weightx = 0;
        c.anchor = GridBagConstraints.NORTHWEST;
        form.add(new JLabel("Text:"), c);
        c.gridx = 1; c.fill = GridBagConstraints.BOTH; c.weightx = 1; c.weighty = 1;
        textArea = new JTextArea(module.getText(), 5, 20);
        textArea.setLineWrap(true);
        textArea.setBorder(BorderFactory.createLoweredBevelBorder());
        form.add(new JScrollPane(textArea), c);

        c.gridx = 0; c.gridy = 3; c.gridwidth = 2; c.fill = GridBagConstraints.NONE; c.weighty = 0;
        c.anchor = GridBagConstraints.WEST;
        libraryCheck = new JCheckBox("Library Module", module.isLibraryModule());
        form.add(libraryCheck, c);

        add(form, BorderLayout.CENTER);

        // Buttons
        JPanel btns = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        JButton ok = new JButton("OK");
        JButton cancel = new JButton("Cancel");
        ok.addActionListener(e -> { confirmed = true; dispose(); });
        cancel.addActionListener(e -> dispose());
        btns.add(ok); btns.add(cancel);
        add(btns, BorderLayout.SOUTH);

        getRootPane().setDefaultButton(ok);
        pack();
        setMinimumSize(new Dimension(360, 280));
        setLocationRelativeTo(parent);
    }

    public boolean isConfirmed() { return confirmed; }

    public void applyTo(Module m) {
        m.setName(nameField.getText().trim().isEmpty() ? m.getName() : nameField.getText().trim());
        m.setShape((ShapeType) shapeBox.getSelectedItem());
        m.setText(textArea.getText());
        m.setLibraryModule(libraryCheck.isSelected());
    }
}
