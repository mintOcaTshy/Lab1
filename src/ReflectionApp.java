import javax.swing.*;
import java.awt.*;
import java.lang.reflect.*;
import java.util.Arrays;

class FunctionNotFoundException extends Exception {
    public FunctionNotFoundException(String message) {
        super(message); // передаємо повідомлення у базовий клас Exception
    }
}

interface ProcessingInterface {
    void executeTask(String name); // метод, який ми будемо профілювати
}

class RealProcessor implements ProcessingInterface {
    @Override
    public void executeTask(String name) {
        try { Thread.sleep(150); } catch (InterruptedException e) {} // імітація затримки роботи
        System.out.println("Обробка даних: " + name);
    }
}

class DebugInvocationHandler implements InvocationHandler {
    private final Object target;
    public DebugInvocationHandler(Object target) { this.target = target; }

    @Override
    public Object invoke(Object proxy, Method method, Object[] args) throws Throwable {
        System.out.println("Виклик методу: " + method.getName()); // трасування імені
        if (args != null) System.out.println("Аргументи: " + Arrays.toString(args));

        long start = System.nanoTime();
        Object result = method.invoke(target, args);
        long end = System.nanoTime();

        System.out.println("Виконано за: " + (end - start) + " нс");
        return result; // повертаємо результат виклику
    }
}

public class ReflectionApp extends JFrame {
    private JTextField classInput, methodInput, paramInput; // поля для введення даних
    private JTextArea displayArea; // область для виводу результатів

    public ReflectionApp() {
        setTitle("Reflection API"); // заголовок вікна
        setSize(1000, 750); // розміри вікна у пікселях
        setDefaultCloseOperation(EXIT_ON_CLOSE); // завершення програми при закритті вікна
        setLocationRelativeTo(null); // центрування на екрані

        initComponents();

        setVisible(true);
    }

    private void initComponents() {
        setLayout(new BorderLayout(10, 10));

        JPanel inputPanel = new JPanel(new GridLayout(3, 2, 10, 10)); // Панель сіткою 3х2
        inputPanel.setBorder(BorderFactory.createTitledBorder("Параметри"));

        classInput = new JTextField("java.lang.String"); // значення за замовчуванням
        methodInput = new JTextField("length");
        paramInput = new JTextField("");

        inputPanel.add(new JLabel("Повна назва класу:"));
        inputPanel.add(classInput);
        inputPanel.add(new JLabel("Метод:"));
        inputPanel.add(methodInput);
        inputPanel.add(new JLabel("Аргументи:"));
        inputPanel.add(paramInput);

        add(inputPanel, BorderLayout.NORTH); // розміщуємо панель зверху

        displayArea = new JTextArea(); // створюємо область тексту
        displayArea.setFont(new Font("Monospaced", Font.PLAIN, 12));
        displayArea.setEditable(false); // забороняємо ручне редагування
        add(new JScrollPane(displayArea), BorderLayout.CENTER); // додаємо прокрутку

        JPanel actions = new JPanel(new FlowLayout()); // нижня панель для кнопок
        String[] labels = {"Аналіз", "Стан", "Виклик", "Масиви", "Proxy"};
        for (String lbl : labels) {
            JButton btn = new JButton(lbl); // створюємо кнопку
            btn.addActionListener(e -> runTask(lbl)); // додаємо обробник натискання
            actions.add(btn);
        }
        add(actions, BorderLayout.SOUTH); // розміщуємо кнопки внизу
    }

    private void runTask(String type) {
        displayArea.setText(""); // очищуємо поле перед новим завданням
        try {
            switch (type) {
                case "Аналіз" -> task1Analyze();
                case "Стан" -> task2State();
                case "Виклик" -> task3Call();
                case "Масиви" -> task4Arrays();
                case "Proxy" -> task5Proxy();
            }
        } catch (Exception ex) {
            displayArea.setText("Помилка: " + ex.toString());
        }
    }

    private void task1Analyze() throws ClassNotFoundException {
        String name = classInput.getText(); // отримуємо ім'я з поля
        Class<?> cls = name.equals("int") ? int.class : Class.forName(name); // отримуємо об'єкт Class

        StringBuilder sb = new StringBuilder("Аналіз: " + cls.getName() + "\n");
        sb.append("Модифікатори: ").append(Modifier.toString(cls.getModifiers())).append("\n");
        sb.append("Пакет: ").append(cls.getPackage() != null ? cls.getPackage().getName() : "немає").append("\n");

        sb.append("\n]Поля[\n");
        for (Field f : cls.getDeclaredFields()) { // перебір усіх оголошених полів
            sb.append("  ").append(f.getType().getSimpleName()).append(" ").append(f.getName()).append("\n");
        }

        sb.append("\n]Методи[\n");
        for (Method m : cls.getDeclaredMethods()) { // перебір усіх оголошених методів
            sb.append("  ").append(m.getReturnType().getSimpleName()).append(" ").append(m.getName()).append("()\n");
        }
        displayArea.setText(sb.toString());
    }

    private void task2State() throws IllegalAccessException {
        DataSample obj = new DataSample(777, "Online"); // створюємо об'єкт для тесту
        displayArea.append("ОБ'ЄКТ ТИПУ: " + obj.getClass().getSimpleName() + "\n");
        for (Field f : obj.getClass().getDeclaredFields()) {
            f.setAccessible(true); // відкриваємо доступ до private полів
            displayArea.append("Поле " + f.getName() + " = " + f.get(obj) + "\n");
        }
    }

    private void task3Call() throws Exception {
        DataSample obj = new DataSample(10, "Tester");
        String mName = methodInput.getText(); // читаємо назву методу з вікна

        Method target = null;
        for (Method m : obj.getClass().getDeclaredMethods()) {
            if (m.getName().equals(mName)) { target = m; break; } // шукаємо збіг імен
        }

        if (target != null) {
            target.setAccessible(true); // дозволяємо виклик private методів
            Object res = target.invoke(obj); // виконуємо метод на об'єкті
            displayArea.setText("Результат " + mName + ": " + res);
        } else {
            throw new FunctionNotFoundException("Метод '" + mName + "' не знайдено!"); // наше виключення
        }
    }

    private void task4Arrays() {
        int[] arr = (int[]) Array.newInstance(int.class, 3); // створюємо масив int розміром 3 через Reflection API
        arr[0] = 100; arr[1] = 200; arr[2] = 300;

        displayArea.append("Початковий масив: " + Arrays.toString(arr) + "\n");

        int[] newArr = (int[]) resize(arr, 5); // змінюємо розмір до 5 елементів
        displayArea.append("Масив після розширення: " + Arrays.toString(newArr) + "\n");

        double[][] matrix = (double[][]) Array.newInstance(double.class, 2, 2);
        displayArea.append("Створено матрицю 2x2 типу double.");
    }

    private Object resize(Object oldArr, int newLen) {
        int oldLen = Array.getLength(oldArr); // отримаємо поточну довжину масиву
        Class<?> type = oldArr.getClass().getComponentType(); // дізнаємося тип елементів
        Object newArr = Array.newInstance(type, newLen); // створимо новий масив
        System.arraycopy(oldArr, 0, newArr, 0, Math.min(oldLen, newLen)); // копіюємо старі дані
        return newArr;
    }

    private void task5Proxy() {
        ProcessingInterface real = new RealProcessor(); // реальний виконавець
        ProcessingInterface proxy = (ProcessingInterface) Proxy.newProxyInstance( // cтворимо проксі-обгортку
                ProcessingInterface.class.getClassLoader(),
                new Class[]{ProcessingInterface.class},
                new DebugInvocationHandler(real)
        );

        displayArea.setText("Proxy: Виклик методу через проксі...\n");
        proxy.executeTask("Lab_Task_1"); // виклик методу
        displayArea.append("\nДеталі профілювання дивіться в консолі.");
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(ReflectionApp::new); // запуск графічного інтерфейсу у спеціальному потоці EDT
    }
}

class DataSample {
    private int id; // приватне поле
    private String status;
    public DataSample(int id, String s) { this.id = id; this.status = s; }
    public String getStatus() { return "Status: " + status; } // Публічний метод
}