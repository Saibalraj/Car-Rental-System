import javax.swing.*;
import javax.swing.table.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.event.*;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.time.*;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.List;
import java.util.stream.Collectors;

public class CarRentalSwing {

    // Files
    private static final Path CARS_CSV = Paths.get("cars.csv");
    private static final Path BOOKINGS_CSV = Paths.get("bookings.csv");

    // Date format
    private static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd");

    // In-memory data
    private final List<Car> cars = new ArrayList<>();
    private final List<Booking> bookings = new ArrayList<>();

    // Swing components
    private JFrame frame;
    private CardLayout rootCards;
    private JPanel rootPanel;

    private JTextField loginUserField;
    private JPasswordField loginPassField;

    private DefaultTableModel carsModel;
    private JTable carsTable;
    private JTextField carIdField, carModelField, carPriceField;

    private JComboBox<String> bookCarCombo;
    private JSpinner bookDateSpinner;
    private JTextField customerNameField;
    private DefaultTableModel availModel;
    private JTable availTable;

    private DefaultTableModel bookingsModel;
    private JTable bookingsTable;

    private User currentUser = null;

    // Constructor
    public CarRentalSwing() {
        loadCars();
        loadBookings();
        SwingUtilities.invokeLater(this::buildUI);
    }

    // ---------------- Models ----------------
    static class Car {
        int id;
        String model;
        double pricePerDay;
        Car(int id, String model, double pricePerDay) { this.id = id; this.model = model; this.pricePerDay = pricePerDay; }
    }

    static class Booking {
        String id;
        int carId;
        String customer;
        LocalDate date;
        Booking(String id, int carId, String customer, LocalDate date) { this.id = id; this.carId = carId; this.customer = customer; this.date = date; }
    }

    static class User {
        String username;
        String password;
        boolean isAdmin;
        User(String u, String p, boolean a) { username = u; password = p; isAdmin = a; }
    }

    // ---------------- Persistence ----------------
    private void loadCars() {
        cars.clear();
        try {
            if (!Files.exists(CARS_CSV)) return;
            List<String> lines = Files.readAllLines(CARS_CSV, StandardCharsets.UTF_8);
            for (String ln : lines) {
                if (ln.trim().isEmpty()) continue;
                String[] p = ln.split(",", -1);
                if (p.length >= 3) {
                    int id = Integer.parseInt(p[0].trim());
                    String model = p[1].trim();
                    double price = Double.parseDouble(p[2].trim());
                    cars.add(new Car(id, model, price));
                }
            }
        } catch (Exception e) { e.printStackTrace(); }
    }

    private void saveCars() {
        try {
            List<String> lines = cars.stream().map(c -> c.id + "," + c.model + "," + c.pricePerDay).collect(Collectors.toList());
            Files.write(CARS_CSV, lines, StandardCharsets.UTF_8, StandardOpenOption.CREATE, StandardOpenOption.TRUNCATE_EXISTING);
        } catch (Exception e) { e.printStackTrace(); }
    }

    private void loadBookings() {
        bookings.clear();
        try {
            if (!Files.exists(BOOKINGS_CSV)) return;
            List<String> lines = Files.readAllLines(BOOKINGS_CSV, StandardCharsets.UTF_8);
            for (String ln : lines) {
                if (ln.trim().isEmpty()) continue;
                String[] p = ln.split(",", -1);
                if (p.length >= 4) {
                    String id = p[0].trim();
                    int carId = Integer.parseInt(p[1].trim());
                    String cust = p[2].trim();
                    LocalDate date = LocalDate.parse(p[3].trim(), DATE_FMT);
                    bookings.add(new Booking(id, carId, cust, date));
                }
            }
        } catch (Exception e) { e.printStackTrace(); }
    }

    private void saveBookings() {
        try {
            List<String> lines = bookings.stream().map(b -> b.id + "," + b.carId + "," + escapeCsv(b.customer) + "," + b.date.format(DATE_FMT)).collect(Collectors.toList());
            Files.write(BOOKINGS_CSV, lines, StandardCharsets.UTF_8, StandardOpenOption.CREATE, StandardOpenOption.TRUNCATE_EXISTING);
        } catch (Exception e) { e.printStackTrace(); }
    }

    private String escapeCsv(String s) {
        if (s.contains(",") || s.contains("\"") || s.contains("\n")) return "\"" + s.replace("\"", "\"\"") + "\"";
        return s;
    }

    // ---------------- UI ----------------
    private void buildUI() {
        frame = new JFrame("Car Rental System");
        frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        frame.setSize(900, 600);
        frame.setLocationRelativeTo(null);

        rootCards = new CardLayout();
        rootPanel = new JPanel(rootCards);

        rootPanel.add(buildLoginPanel(), "login");
        rootPanel.add(buildMainPanel(), "main");

        frame.setContentPane(rootPanel);
        frame.setVisible(true);
        rootCards.show(rootPanel, "login");
    }

    private JPanel buildLoginPanel() {
        JPanel p = new JPanel(new BorderLayout());
        p.setBorder(new EmptyBorder(40, 120, 40, 120));

        JLabel title = new JLabel("<html><h1>Car Rental System</h1></html>", SwingConstants.CENTER);
        p.add(title, BorderLayout.NORTH);

        JPanel form = new JPanel(new GridBagLayout());
        GridBagConstraints g = new GridBagConstraints();
        g.insets = new Insets(8,8,8,8);
        g.gridx = 0; g.gridy = 0; form.add(new JLabel("Username:"), g);
        g.gridx = 1; loginUserField = new JTextField(18); form.add(loginUserField, g);
        g.gridx = 0; g.gridy = 1; form.add(new JLabel("Password:"), g);
        g.gridx = 1; loginPassField = new JPasswordField(18); form.add(loginPassField, g);
        g.gridx = 1; g.gridy = 2;
        JButton loginBtn = new JButton("Login");
        JButton guestBtn = new JButton("Continue as Guest");
        JPanel btns = new JPanel(new FlowLayout(FlowLayout.RIGHT)); btns.add(guestBtn); btns.add(loginBtn);
        form.add(btns, g);

        p.add(form, BorderLayout.CENTER);

        loginBtn.addActionListener(e -> doLogin());
        guestBtn.addActionListener(e -> { currentUser = new User("Guest", "", false); rootCards.show(rootPanel, "main"); });

        return p;
    }

    private void doLogin() {
        String u = loginUserField.getText().trim();
        String pass = new String(loginPassField.getPassword());
        if (u.equals("admin") && pass.equals("admin123")) {
            currentUser = new User("admin","admin123", true);
            rootCards.show(rootPanel, "main");
        } else {
            JOptionPane.showMessageDialog(frame, "Invalid credentials.");
        }
    }

    private JPanel buildMainPanel() {
        JPanel p = new JPanel(new BorderLayout());
        JMenuBar mb = new JMenuBar();
        JMenu file = new JMenu("File");
        JMenuItem logout = new JMenuItem("Logout");
        JMenuItem exit = new JMenuItem("Exit");
        file.add(logout); file.add(exit);
        mb.add(file);
        frame.setJMenuBar(mb);

        logout.addActionListener(e -> {
            currentUser = null;
            loginUserField.setText(""); loginPassField.setText("");
            rootCards.show(rootPanel, "login");
        });
        exit.addActionListener(e -> System.exit(0));

        JTabbedPane tabs = new JTabbedPane();

        tabs.add("Cars", buildCarsTab());
        tabs.add("Book Car", buildBookingTab());
        tabs.add("Availability", buildAvailabilityTab());
        tabs.add("Admin", buildAdminTab());

        p.add(tabs, BorderLayout.CENTER);
        return p;
    }

    // -------- Cars Tab --------
    private JPanel buildCarsTab() {
        JPanel p = new JPanel(new BorderLayout(8,8));
        p.setBorder(new EmptyBorder(8,8,8,8));

        carsModel = new DefaultTableModel(new Object[]{"ID","Model","Price/day"},0) {
            public boolean isCellEditable(int r,int c){ return false; }
        };
        carsTable = new JTable(carsModel);
        reloadCarsModel();

        JPanel top = new JPanel(new FlowLayout(FlowLayout.LEFT,8,8));
        top.add(new JLabel("ID:")); carIdField = new JTextField(5); top.add(carIdField);
        top.add(new JLabel("Model:")); carModelField = new JTextField(10); top.add(carModelField);
        top.add(new JLabel("Price/day:")); carPriceField = new JTextField(6); top.add(carPriceField);

        JButton addBtn = new JButton("Add Car");
        JButton delBtn = new JButton("Delete Selected");
        JButton saveBtn = new JButton("Save Cars");
        top.add(addBtn); top.add(delBtn); top.add(saveBtn);

        addBtn.addActionListener(e -> {
            try {
                int id = Integer.parseInt(carIdField.getText().trim());
                String model = carModelField.getText().trim();
                double price = Double.parseDouble(carPriceField.getText().trim());
                for (Car c : cars) if (c.id == id) { JOptionPane.showMessageDialog(frame,"Car exists"); return; }
                cars.add(new Car(id,model,price));
                saveCars(); reloadCarsModel();
                carIdField.setText(""); carModelField.setText(""); carPriceField.setText("");
            } catch(Exception ex){ JOptionPane.showMessageDialog(frame,"Invalid input"); }
        });

        delBtn.addActionListener(e -> {
            int r = carsTable.getSelectedRow(); if(r==-1) return;
            int modelRow = carsTable.convertRowIndexToModel(r);
            int id = (int) carsModel.getValueAt(modelRow,0);
            int yn = JOptionPane.showConfirmDialog(frame,"Delete car "+id+"?","Confirm",JOptionPane.YES_NO_OPTION);
            if(yn==JOptionPane.YES_OPTION){
                cars.removeIf(c->c.id==id);
                bookings.removeIf(b->b.carId==id);
                saveCars(); saveBookings();
                reloadCarsModel(); reloadBookingsModel();
            }
        });

        saveBtn.addActionListener(e -> { saveCars(); JOptionPane.showMessageDialog(frame,"Cars saved."); });

        p.add(top, BorderLayout.NORTH);
        p.add(new JScrollPane(carsTable), BorderLayout.CENTER);

        return p;
    }

    private void reloadCarsModel() {
        carsModel.setRowCount(0);
        cars.sort(Comparator.comparingInt(c->c.id));
        for(Car c: cars) carsModel.addRow(new Object[]{c.id,c.model,c.pricePerDay});
        reloadBookingCombo();
    }

    // -------- Booking Tab --------
    private JPanel buildBookingTab() {
        JPanel p = new JPanel(new BorderLayout(8,8));
        p.setBorder(new EmptyBorder(8,8,8,8));

        JPanel top = new JPanel(new FlowLayout(FlowLayout.LEFT,8,8));
        top.add(new JLabel("Customer:"));
        customerNameField = new JTextField(14); top.add(customerNameField);

        top.add(new JLabel("Date:"));
        bookDateSpinner = new JSpinner(new SpinnerDateModel(new Date(), null, null, Calendar.DAY_OF_MONTH));
        bookDateSpinner.setEditor(new JSpinner.DateEditor(bookDateSpinner, "yyyy-MM-dd"));
        top.add(bookDateSpinner);

        top.add(new JLabel("Car:"));
        bookCarCombo = new JComboBox<>();
        reloadBookingCombo();
        top.add(bookCarCombo);

        JButton checkBtn = new JButton("Check Availability");
        JButton bookBtn = new JButton("Book");
        JButton exportCsvBtn = new JButton("Export Bookings CSV");
        top.add(checkBtn); top.add(bookBtn); top.add(exportCsvBtn);

        p.add(top, BorderLayout.NORTH);

        availModel = new DefaultTableModel(new Object[]{"Car ID","Model","Price/day","Status"},0){
            public boolean isCellEditable(int r,int c){ return false; }
        };
        availTable = new JTable(availModel);
        p.add(new JScrollPane(availTable), BorderLayout.CENTER);

        checkBtn.addActionListener(e -> refreshAvailability());
        bookBtn.addActionListener(e -> doBook());
        exportCsvBtn.addActionListener(e -> exportBookingsCsv());

        return p;
    }

    private void reloadBookingCombo() {
        if(bookCarCombo==null) return;
        bookCarCombo.removeAllItems();
        cars.stream().sorted(Comparator.comparingInt(c->c.id)).forEach(c -> bookCarCombo.addItem(c.id+" - "+c.model));
    }

    private void refreshAvailability() {
        Date d = (Date) bookDateSpinner.getValue();
        LocalDate ld = Instant.ofEpochMilli(d.getTime()).atZone(ZoneId.systemDefault()).toLocalDate();
        availModel.setRowCount(0);
        for(Car c: cars){
            boolean booked = bookings.stream().anyMatch(b->b.carId==c.id && b.date.equals(ld));
            availModel.addRow(new Object[]{c.id,c.model,c.pricePerDay, booked?"Booked":"Available"});
        }
    }

    private void doBook() {
        String cust = customerNameField.getText().trim();
        if(cust.isEmpty()){ JOptionPane.showMessageDialog(frame,"Customer required"); return; }
        if(bookCarCombo.getItemCount()==0){ JOptionPane.showMessageDialog(frame,"No cars"); return; }
        String sel = (String) bookCarCombo.getSelectedItem();
        int carId = Integer.parseInt(sel.split(" - ")[0].trim());
        Date d = (Date) bookDateSpinner.getValue();
        LocalDate ld = Instant.ofEpochMilli(d.getTime()).atZone(ZoneId.systemDefault()).toLocalDate();

        boolean already = bookings.stream().anyMatch(b->b.carId==carId && b.date.equals(ld));
        if(already){ JOptionPane.showMessageDialog(frame,"Already booked"); return; }

        String id = "B"+(bookings.size()+1);
        bookings.add(new Booking(id,carId,cust,ld));
        saveBookings();
        refreshAvailability();
        reloadBookingsModel();
        JOptionPane.showMessageDialog(frame,"Booked car "+carId+" for "+cust+" on "+ld.format(DATE_FMT));
        customerNameField.setText("");
    }

    // -------- Availability Tab --------
    private JPanel buildAvailabilityTab() {
        JPanel p = new JPanel(new BorderLayout(8,8));
        p.setBorder(new EmptyBorder(8,8,8,8));
        JPanel top = new JPanel(new FlowLayout(FlowLayout.LEFT,8,8));
        top.add(new JLabel("Date:"));
        JSpinner spinner = new JSpinner(new SpinnerDateModel(new Date(), null, null, Calendar.DAY_OF_MONTH));
        spinner.setEditor(new JSpinner.DateEditor(spinner,"yyyy-MM-dd"));
        top.add(spinner);
        JButton showBtn = new JButton("Show");
        top.add(showBtn);
        p.add(top,BorderLayout.NORTH);

        DefaultTableModel calModel = new DefaultTableModel(new Object[]{"Car ID","Model","Customer"},0){
            public boolean isCellEditable(int r,int c){ return false; }
        };
        JTable calTable = new JTable(calModel);
        p.add(new JScrollPane(calTable),BorderLayout.CENTER);

        showBtn.addActionListener(e->{
            calModel.setRowCount(0);
            Date d = (Date) spinner.getValue();
            LocalDate ld = Instant.ofEpochMilli(d.getTime()).atZone(ZoneId.systemDefault()).toLocalDate();
            for(Car c: cars){
                Optional<Booking> ob = bookings.stream().filter(b->b.carId==c.id && b.date.equals(ld)).findFirst();
                if(ob.isPresent()) calModel.addRow(new Object[]{c.id,c.model,ob.get().customer});
                else calModel.addRow(new Object[]{c.id,c.model,""});
            }
        });

        return p;
    }

    // -------- Admin Tab --------
    private JPanel buildAdminTab() {
        JPanel p = new JPanel(new BorderLayout(8,8));
        p.setBorder(new EmptyBorder(8,8,8,8));
        JPanel top = new JPanel(new FlowLayout(FlowLayout.LEFT,8,8));
        JButton refreshBtn = new JButton("Refresh");
        JButton cancelBtn = new JButton("Cancel Booking");
        JButton exportBtn = new JButton("Export CSV");
        top.add(refreshBtn); top.add(cancelBtn); top.add(exportBtn);
        p.add(top,BorderLayout.NORTH);

        bookingsModel = new DefaultTableModel(new Object[]{"ID","Car ID","Customer","Date"},0){
            public boolean isCellEditable(int r,int c){ return false; }
        };
        bookingsTable = new JTable(bookingsModel);
        reloadBookingsModel();

        p.add(new JScrollPane(bookingsTable),BorderLayout.CENTER);

        refreshBtn.addActionListener(e->reloadBookingsModel());
        cancelBtn.addActionListener(e->{
            int r = bookingsTable.getSelectedRow(); if(r==-1) return;
            int mr = bookingsTable.convertRowIndexToModel(r);
            String id = (String) bookingsModel.getValueAt(mr,0);
            int yn = JOptionPane.showConfirmDialog(frame,"Cancel booking "+id+"?","Confirm",JOptionPane.YES_NO_OPTION);
            if(yn==JOptionPane.YES_OPTION){
                bookings.removeIf(b->b.id.equals(id));
                saveBookings(); reloadBookingsModel(); JOptionPane.showMessageDialog(frame,"Canceled");
            }
        });
        exportBtn.addActionListener(e->exportBookingsCsv());

        return p;
    }

    private void reloadBookingsModel() {
        bookingsModel.setRowCount(0);
        bookings.stream().sorted(Comparator.comparing((Booking b)->b.date).thenComparing(b->b.carId))
                .forEach(b->bookingsModel.addRow(new Object[]{b.id,b.carId,b.customer,b.date.format(DATE_FMT)}));
    }

    private void exportBookingsCsv() {
        JFileChooser fc = new JFileChooser();
        fc.setSelectedFile(new File("bookings_export.csv"));
        int res = fc.showSaveDialog(frame);
        if(res!=JFileChooser.APPROVE_OPTION) return;
        File f = fc.getSelectedFile();
        try{
            List<String> lines = new ArrayList<>();
            lines.add("BookingID,CarID,Customer,Date");
            for(Booking b: bookings) lines.add(b.id+","+b.carId+","+escapeCsv(b.customer)+","+b.date.format(DATE_FMT));
            Files.write(f.toPath(), lines, StandardCharsets.UTF_8);
            JOptionPane.showMessageDialog(frame,"Exported to "+f.getAbsolutePath());
        }catch(Exception ex){ ex.printStackTrace(); JOptionPane.showMessageDialog(frame,"Export failed"); }
    }

    // ---------------- Main ----------------
    public static void main(String[] args) {
        new CarRentalSwing();
    }
}
