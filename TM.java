package taskm;
import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.io.*;
import java.util.ArrayList;
import java.util.Comparator;
import java.text.DateFormat;
import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.Date;
import javax.sound.sampled.*;

public class TM extends JFrame {
    private static final long serialVersionUID = 1L;

    public TM() {
        setTitle("Task Manager");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(300, 200);
        setLocationRelativeTo(null);

        JLabel usernameLabel = new JLabel("Username:");
        JLabel passwordLabel = new JLabel("Password:");

        JTextField usernameField = new JTextField(15);
        JPasswordField passwordField = new JPasswordField(15);

        JButton loginButton = new JButton("Login");

        loginButton.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                String username = usernameField.getText();
                String password = new String(passwordField.getPassword());

                if (login(username, password)) {
                    openTaskManager(username);
                } else {
                    JOptionPane.showMessageDialog(TM.this, "Invalid username or password. Please try again.");
                }
            }
        });

        JPanel loginPanel = new JPanel();
        loginPanel.setLayout(new GridLayout(4, 2));
        loginPanel.add(usernameLabel);
        loginPanel.add(usernameField);
        loginPanel.add(passwordLabel);
        loginPanel.add(passwordField);
        loginPanel.add(new JLabel());
        loginPanel.add(loginButton);
        loginPanel.add(new JLabel());

        setLayout(new BorderLayout());
        add(loginPanel, BorderLayout.CENTER);
    }

    private boolean login(String username, String password) {
        return username.equals("admin") && password.equals("admin");
    }

    private void openTaskManager(String username) {
        TaskManagerFrame taskManagerFrame = new TaskManagerFrame(username);
        taskManagerFrame.setVisible(true);
        dispose();
    }

    private class TaskManagerFrame extends JFrame {
        private ArrayList<Task> tasks;
        private JTable taskTable;
        private DefaultTableModel tableModel;
        private String username;
        private Timer timer;

        public TaskManagerFrame(String username) {
            this.username = username;

            setTitle("Task Manager");
            setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
            setSize(600, 400);
            setLocationRelativeTo(null);

            tasks = new ArrayList<>();
            tableModel = new DefaultTableModel(new Object[]{"Title", "Description", "Priority", "Due Date", "Hours"}, 0);
            taskTable = new JTable(tableModel);

            JButton addButton = new JButton("Add");
            JButton editButton = new JButton("Edit");
            JButton deleteButton = new JButton("Delete");

            addButton.addActionListener(new ActionListener() {
                @Override
                public void actionPerformed(ActionEvent e) {
                    addTask();
                }
            });

            editButton.addActionListener(new ActionListener() {
                @Override
                public void actionPerformed(ActionEvent e) {
                    editTask();
                }
            });

            deleteButton.addActionListener(new ActionListener() {
                @Override
                public void actionPerformed(ActionEvent e) {
                    deleteTask();
                }
            });

            JPanel buttonPanel = new JPanel();
            buttonPanel.setLayout(new FlowLayout());
            buttonPanel.add(addButton);
            buttonPanel.add(editButton);
            buttonPanel.add(deleteButton);

            JScrollPane scrollPane = new JScrollPane(taskTable);

            setLayout(new BorderLayout());
            add(scrollPane, BorderLayout.CENTER);
            add(buttonPanel, BorderLayout.SOUTH);

            loadTasksFromFile();
            startAlarmSystem();
        }

        private void startAlarmSystem() {
            timer = new Timer(60000, new ActionListener() {
                @Override
                public void actionPerformed(ActionEvent e) {
                    checkForDueTasks();
                }
            });
            timer.start();
        }

        private void checkForDueTasks() {
            Date now = new Date();
            SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm");
            for (Task task : tasks) {
                try {
                    Date dueDate = sdf.parse(task.dueDate + " " + task.dueTime);
                    if (dueDate.equals(now) || dueDate.before(now)) {
                        playAlarmSound();
                        JOptionPane.showMessageDialog(this, "Task due: " + task.title);
                    }
                } catch (ParseException e) {
                    e.printStackTrace();
                }
            }
        }

        private void playAlarmSound() {
            try {
                AudioInputStream audioInputStream = AudioSystem.getAudioInputStream(new File("alarm.wav"));
                Clip clip = AudioSystem.getClip();
                clip.open(audioInputStream);
                clip.start();
            } catch (Exception e) {
                e.printStackTrace();
            }
        }

        private void loadTasksFromFile() {
            File file = new File(username + ".txt");
            if (!file.exists()) {
                try {
                    file.createNewFile(); // Create the file if it doesn't exist
                } catch (IOException e) {
                    e.printStackTrace();
                    JOptionPane.showMessageDialog(this, "Error creating task file.");
                    return;
                }
            }

            try (BufferedReader reader = new BufferedReader(new FileReader(file))) {
                String line;
                while ((line = reader.readLine()) != null) {
                    String[] taskData = line.split(",");
                    String title = taskData[0];
                    String description = taskData[1];
                    String priority = taskData[2];
                    String dueDate = taskData[3];
                    String dueTime = taskData[4];
                    tasks.add(new Task(title, description, priority, dueDate, dueTime));
                }
            } catch (IOException e) {
                e.printStackTrace();
            }

            tasks.sort(Comparator.comparingInt(task -> getPriorityValue(task.priority)));

            for (Task task : tasks) {
                tableModel.addRow(new Object[]{task.title, task.description, task.priority, task.dueDate, task.dueTime});
            }
        }

        private int getPriorityValue(String priority) {
            switch (priority) {
                case "high": return 0;
                case "medium": return 1;
                case "low": return 2;
                default: return 3;
            }
        }

        private void addTask() {
            String title = JOptionPane.showInputDialog(TaskManagerFrame.this, "Enter the task title:");
            String description = JOptionPane.showInputDialog(TaskManagerFrame.this, "Enter the task description:");

            String[] priorityOptions = {"high", "medium", "low"};
            String priority = (String) JOptionPane.showInputDialog(
                TaskManagerFrame.this,
                "Select the task priority:",
                "Priority",
                JOptionPane.PLAIN_MESSAGE,
                null,
                priorityOptions,
                "medium"
            );

            String dueDate;
            while (true) {
                dueDate = JOptionPane.showInputDialog(TaskManagerFrame.this, "Enter the task due date (yyyy-mm-dd):");
                if (isValidDateFormat(dueDate)) {
                    break;
                } else {
                    JOptionPane.showMessageDialog(TaskManagerFrame.this, "Invalid date format. Please enter the date in yyyy-mm-dd format.");
                }
            }

            String dueTime = JOptionPane.showInputDialog(TaskManagerFrame.this, "Enter the task due time (HH:mm):");
            while (!isValidTimeFormat(dueTime)) {
                dueTime = JOptionPane.showInputDialog(TaskManagerFrame.this, "Invalid time format. Please enter the time in HH:mm format:");
            }

            String hours = JOptionPane.showInputDialog(TaskManagerFrame.this, "Enter the estimated hours to complete the task:");
            
            Task task = new Task(title, description, priority, dueDate, dueTime);
            tasks.add(task);
            tableModel.addRow(new Object[]{task.title, task.description, task.priority, task.dueDate, dueTime});

            saveTasksToFile();
        }

        private boolean isValidDateFormat(String date) {
            DateFormat dateFormat = new SimpleDateFormat("yyyy-MM-dd");
            dateFormat.setLenient(false);
            try {
                dateFormat.parse(date);
                return true;
            } catch (ParseException e) {
                return false;
            }
        }

        private boolean isValidTimeFormat(String time) {
            DateFormat timeFormat = new SimpleDateFormat("HH:mm");
            timeFormat.setLenient(false);
            try {
                timeFormat.parse(time);
                return true;
            } catch (ParseException e) {
                return false;
            }
        }

        private void editTask() {
            int selectedRow = taskTable.getSelectedRow();
            if (selectedRow != -1) {
                Task task = tasks.get(selectedRow);

                String title = JOptionPane.showInputDialog(TaskManagerFrame.this, "Enter the new task title:", task.title);
                String description = JOptionPane.showInputDialog(TaskManagerFrame.this, "Enter the new task description:", task.description);

                String[] priorityOptions = {"high", "medium", "low"};
                String priority = (String) JOptionPane.showInputDialog(
                    TaskManagerFrame.this,
                    "Select the new task priority:",
                    "Priority",
                    JOptionPane.PLAIN_MESSAGE,
                    null,
                    priorityOptions,
                    task.priority
                );

                String dueDate;
                while (true) {
                    dueDate = JOptionPane.showInputDialog(TaskManagerFrame.this, "Enter the new task due date (yyyy-mm-dd):");
                    if (isValidDateFormat(dueDate)) {
                        break;
                    } else {
                        JOptionPane.showMessageDialog(TaskManagerFrame.this, "Invalid date format. Please enter the date in yyyy-mm-dd format.");
                    }
                }

                String dueTime;
                while (true) {
                    dueTime = JOptionPane.showInputDialog(TaskManagerFrame.this, "Enter the new task due time (HH:mm):");
                    if (isValidTimeFormat(dueTime)) {
                        break;
                    } else {
                        JOptionPane.showMessageDialog(TaskManagerFrame.this, "Invalid time format. Please enter the time in HH:mm format.");
                    }
                }

                String hours = JOptionPane.showInputDialog(TaskManagerFrame.this, "Enter the estimated hours to complete the task:", task.hours);

                task.title = title;
                task.description = description;
                task.priority = priority;
                task.dueDate = dueDate;
                task.dueTime = dueTime;
                task.hours = hours;

                tableModel.setValueAt(task.title, selectedRow, 0);
                tableModel.setValueAt(task.description, selectedRow, 1);
                tableModel.setValueAt(task.priority, selectedRow, 2);
                tableModel.setValueAt(task.dueDate, selectedRow, 3);
                tableModel.setValueAt(task.dueTime, selectedRow, 4);

                saveTasksToFile();
            }
        }

        private void deleteTask() {
            int selectedRow = taskTable.getSelectedRow();
            if (selectedRow != -1) {
                tasks.remove(selectedRow);
                tableModel.removeRow(selectedRow);
                saveTasksToFile();
            }
        }

        private void saveTasksToFile() {
            try (BufferedWriter writer = new BufferedWriter(new FileWriter(username + ".txt"))) {
                for (Task task : tasks) {
                    writer.write(task.title + "," + task.description + "," + task.priority + "," + task.dueDate + "," + task.dueTime);
                    writer.newLine();
                }
            } catch (IOException e) {
                e.printStackTrace();
                JOptionPane.showMessageDialog(TaskManagerFrame.this, "Error occurred while saving tasks to file.");
            }
        }

        private class Task {
            private String title;
            private String description;
            private String priority;
            private String dueDate;
            private String dueTime;
            private String hours;

            public Task(String title, String description, String priority, String dueDate, String dueTime) {
                this.title = title;
                this.description = description;
                this.priority = priority;
                this.dueDate = dueDate;
                this.dueTime = dueTime;
                this.hours = "0"; // Default value for hours
            }
        }
    }

    public static void main(String args[]) {
        java.awt.EventQueue.invokeLater(new Runnable() {
            public void run() {
                new TM().setVisible(true);
            }
        });
    }
}


