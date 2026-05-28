/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 */

package com.mycompany.galeria;


import javax.swing.*;
import java.awt.*;
import java.awt.event.ActionEvent;
import java.io.File;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;
import java.util.stream.Collectors;

/**
 * DEMO en memoria:
 * - Usuarios y galerías sólo existen mientras la app está abierta.
 * - Usuario admin por defecto:
 *      usuario: admin
 *      contraseña: admin
 *
 * FUNCIONES:
 * ✔ Login
 * ✔ Contraseñas encriptadas SHA-256
 * ✔ Roles admin
 * ✔ Crear/modificar usuarios
 * ✔ Galería personal
 * ✔ Máximo 5 imágenes
 * ✔ Descripción de imágenes
 * ✔ Cerrar sesión
 */

public class Galeria{

    public static void main(String[] args) {

        // Crear usuario admin inicial
        InMemoryStore.init();

        EventQueue.invokeLater(() -> {
            LoginFrame login = new LoginFrame();
            login.setVisible(true);
        });
    }
}

/***********************  ALMACÉN EN MEMORIA  **********************/
class InMemoryStore {

    static final List<User> USERS = new ArrayList<>();

    static void init() {

        if (USERS.isEmpty()) {

            USERS.add(
                new User(
                    "admin",
                    Crypto.hash("admin"),
                    true
                )
            );
        }
    }

    static User find(String username) {

        return USERS.stream()
                .filter(u -> u.username.equals(username))
                .findFirst()
                .orElse(null);
    }

    static void save(User user) {

        User existing = find(user.username);

        if (existing == null) {

            USERS.add(user);

        } else {

            existing.passwordHash = user.passwordHash;
            existing.admin = user.admin;
        }
    }
}

/*************************  ENCRIPTACIÓN  *************************/
class Crypto {

    static String hash(String plain) {

        try {

            MessageDigest md = MessageDigest.getInstance("SHA-256");

            byte[] digest = md.digest(
                    plain.getBytes(StandardCharsets.UTF_8)
            );

            return Base64.getEncoder().encodeToString(digest);

        } catch (NoSuchAlgorithmException e) {

            throw new RuntimeException(e);
        }
    }
}

/*************************  MODELOS  *************************/
class User {

    final String username;

    String passwordHash;

    boolean admin;

    final List<GalleryItem> gallery = new ArrayList<>();

    User(String username, String passwordHash, boolean admin) {

        this.username = username;
        this.passwordHash = passwordHash;
        this.admin = admin;
    }
}

class GalleryItem {

    final File file;

    final String description;

    GalleryItem(File file, String description) {

        this.file = file;
        this.description = description;
    }
}

/***************************  LOGIN  *****************************/
class LoginFrame extends JFrame {

    private final JTextField userField = new JTextField(15);

    private final JPasswordField passField = new JPasswordField(15);

    LoginFrame() {

        super("Login");

        build();
    }

    private void build() {

        JPanel panel = new JPanel(new GridBagLayout());

        GridBagConstraints g = new GridBagConstraints();

        g.insets = new Insets(4, 4, 4, 4);

        g.fill = GridBagConstraints.HORIZONTAL;

        // Usuario
        g.gridx = 0;
        g.gridy = 0;

        panel.add(new JLabel("Usuario:"), g);

        g.gridx = 1;

        panel.add(userField, g);

        // Contraseña
        g.gridx = 0;
        g.gridy = 1;

        panel.add(new JLabel("Contraseña:"), g);

        g.gridx = 1;

        panel.add(passField, g);

        // Botón login
        JButton loginBtn = new JButton("Ingresar");

        loginBtn.addActionListener(this::onLogin);

        g.gridx = 0;
        g.gridy = 2;
        g.gridwidth = 2;

        panel.add(loginBtn, g);

        setContentPane(panel);

        pack();

        setLocationRelativeTo(null);

        setDefaultCloseOperation(EXIT_ON_CLOSE);
    }

    private void onLogin(ActionEvent e) {

        String username = userField.getText().trim();

        String password = new String(passField.getPassword());

        User user = InMemoryStore.find(username);

        if (user != null &&
                user.passwordHash.equals(Crypto.hash(password))) {

            dispose();

            MainFrame main = new MainFrame(user);

            main.setVisible(true);

        } else {

            JOptionPane.showMessageDialog(
                    this,
                    "Credenciales incorrectas",
                    "Error",
                    JOptionPane.ERROR_MESSAGE
            );
        }
    }

    // Limpiar campos
    public void clearFields() {

        userField.setText("");

        passField.setText("");
    }
}

/***********************  VENTANA PRINCIPAL  **********************/
class MainFrame extends JFrame {

    private final User currentUser;

    MainFrame(User user) {

        super("Sistema - " + user.username);

        this.currentUser = user;

        setLayout(new BorderLayout());

        // Tabs
        JTabbedPane tabs = new JTabbedPane();

        tabs.add("Galería", new GalleryPanel(user));

        if (user.admin) {

            tabs.add("Usuarios", new UserAdminPanel());
        }

        // Botón cerrar sesión
        JButton logoutBtn = new JButton("Cerrar sesión");

        logoutBtn.addActionListener(e -> logout());

        JPanel topPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT));

        topPanel.add(logoutBtn);

        add(topPanel, BorderLayout.NORTH);

        add(tabs, BorderLayout.CENTER);

        setSize(900, 600);

        setLocationRelativeTo(null);

        setDefaultCloseOperation(EXIT_ON_CLOSE);
    }

    private void logout() {

        dispose();

        LoginFrame login = new LoginFrame();

        login.clearFields();

        login.setVisible(true);
    }
}

/***********************  PANEL GALERÍA  **************************/
class GalleryPanel extends JPanel {

    private static final int MAX = 5;

    private final User user;

    private final JPanel thumbs =
            new JPanel(new FlowLayout(FlowLayout.LEFT, 15, 15));

    GalleryPanel(User user) {

        super(new BorderLayout());

        this.user = user;

        JButton addBtn = new JButton("Añadir imagen");

        addBtn.addActionListener(this::addImage);

        add(addBtn, BorderLayout.NORTH);

        add(new JScrollPane(thumbs), BorderLayout.CENTER);

        refresh();
    }

    private void refresh() {

        thumbs.removeAll();

        for (GalleryItem gi : user.gallery) {

            JPanel card = new JPanel();

            card.setLayout(new BorderLayout());

            card.setPreferredSize(new Dimension(140, 140));

            card.setBorder(
                    BorderFactory.createLineBorder(Color.GRAY)
            );

            JLabel image = makeThumb(gi.file);

            image.setHorizontalAlignment(SwingConstants.CENTER);

            image.setToolTipText(gi.description);

            JLabel desc = new JLabel(
                    gi.description,
                    SwingConstants.CENTER
            );

            card.add(image, BorderLayout.CENTER);

            card.add(desc, BorderLayout.SOUTH);

            thumbs.add(card);
        }

        revalidate();

        repaint();
    }

    private void addImage(ActionEvent e) {

        if (user.gallery.size() >= MAX) {

            JOptionPane.showMessageDialog(
                    this,
                    "Máximo de " + MAX + " imágenes alcanzado"
            );

            return;
        }

        JFileChooser fc = new JFileChooser();

        int result = fc.showOpenDialog(this);

        if (result == JFileChooser.APPROVE_OPTION) {

            File image = fc.getSelectedFile();

            String desc = JOptionPane.showInputDialog(
                    this,
                    "Descripción de la imagen:"
            );

            if (desc == null || desc.trim().isEmpty()) {

                return;
            }

            user.gallery.add(
                    new GalleryItem(image, desc)
            );

            refresh();
        }
    }

    private JLabel makeThumb(File imgFile) {

        ImageIcon icon =
                new ImageIcon(imgFile.getAbsolutePath());

        Image scaled =
                icon.getImage().getScaledInstance(
                        120,
                        90,
                        Image.SCALE_SMOOTH
                );

        return new JLabel(new ImageIcon(scaled));
    }
}

/***********************  ADMIN USUARIOS  *************************/
class UserAdminPanel extends JPanel {

    private final JList<String> list = new JList<>();

    UserAdminPanel() {

        super(new BorderLayout());

        list.setSelectionMode(
                ListSelectionModel.SINGLE_SELECTION
        );

        refreshList();

        add(new JScrollPane(list), BorderLayout.CENTER);

        JButton addBtn =
                new JButton("Nuevo / Modificar");

        addBtn.addActionListener(e -> addOrEdit());

        add(addBtn, BorderLayout.SOUTH);
    }

    private void refreshList() {

        List<String> names =
                InMemoryStore.USERS.stream()
                        .map(u ->
                                u.username +
                                (u.admin ? " (admin)" : "")
                        )
                        .collect(Collectors.toList());

        list.setListData(
                names.toArray(new String[0])
        );
    }

    private void addOrEdit() {

        JPanel panel =
                new JPanel(new GridLayout(0, 2, 4, 4));

        JTextField userField = new JTextField();

        JPasswordField passField =
                new JPasswordField();

        JCheckBox adminChk =
                new JCheckBox("Administrador");

        panel.add(new JLabel("Usuario:"));
        panel.add(userField);

        panel.add(new JLabel("Contraseña:"));
        panel.add(passField);

        panel.add(new JLabel(""));
        panel.add(adminChk);

        int op = JOptionPane.showConfirmDialog(
                this,
                panel,
                "Crear / Modificar Usuario",
                JOptionPane.OK_CANCEL_OPTION
        );

        if (op == JOptionPane.OK_OPTION) {

            String username =
                    userField.getText().trim();

            String password =
                    new String(passField.getPassword());

            if (username.isEmpty() ||
                    password.isEmpty()) {

                JOptionPane.showMessageDialog(
                        this,
                        "Usuario y contraseña requeridos"
                );

                return;
            }

            User newUser = new User(
                    username,
                    Crypto.hash(password),
                    adminChk.isSelected()
            );

            InMemoryStore.save(newUser);

            refreshList();

            JOptionPane.showMessageDialog(
                    this,
                    "Usuario guardado correctamente"
            );
        }
    }
}