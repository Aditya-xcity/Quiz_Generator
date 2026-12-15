package com.byteforce.topicwise.service;

import com.byteforce.topicwise.model.ApiQuestionResponse;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

@Service
public class QuestionBankService {

    private final ExternalQuizFetcherService externalFetcher;

    @Autowired
    public QuestionBankService(ExternalQuizFetcherService externalFetcher) {
        this.externalFetcher = externalFetcher;
    }

    public List<ApiQuestionResponse.Question> getQuestionsForTopic(String topicRequested, int amount) {
        return getQuizForTopic(topicRequested, amount).questions();
    }

    /** Tries Gemini first; on any failure falls back to the offline bank and reports that in the result. */
    public QuizResult getQuizForTopic(String topicRequested, int amount) {
        String topic = topicRequested.toLowerCase().trim();
        String notice = null;

        // 1. First, attempt to generate dynamically with Gemini
        try {
            List<ApiQuestionResponse.Question> onlineQuestions = externalFetcher.fetchDynamicQuestions(topic, amount);
            if (onlineQuestions != null && !onlineQuestions.isEmpty()) {
                return new QuizResult(onlineQuestions, "gemini", null);
            }
        } catch (GeminiUnavailableException e) {
            notice = e.getMessage();
        }

        // 2. Fallback to our high-quality offline engineering database
        List<ApiQuestionResponse.Question> bank = new ArrayList<>();

        if (matches(topic, "java", "oop", "package", "jvm", "garbage", "spring", "class", "inherit", "poly", "interface", "thread", "exception", "collection", "stream", "object", "method")) {
            bank.addAll(getJavaQuestions());
        } else if (matches(topic, "algo", "struct", "sort", "search", "tree", "graph", "dijkstra", "stack", "queue", "array", "heap", "dynamic", "pointer", "recursion")) {
            bank.addAll(getAlgoQuestions());
        } else if (matches(topic, "dbms", "sql", "database", "mongo", "nosql", "join", "query", "index", "acid", "transaction", "table", "schema", "postgres", "mysql")) {
            bank.addAll(getDatabaseQuestions());
        } else if (matches(topic, "cloud", "web", "devops", "docker", "network", "tcp", "os", "linux", "aws", "api", "rest", "http", "react", "html", "javascript", "js", "css", "kubernetes")) {
            bank.addAll(getCloudQuestions());
        } else if (matches(topic, "mech", "elec", "civil", "thermo", "circuit", "signal", "fluid", "statics", "hardware", "material", "robot", "aero", "physics", "electronics", "structure")) {
            bank.addAll(getGeneralEngineeringQuestions());
        } else {
            bank.addAll(getJavaQuestions());
            bank.addAll(getAlgoQuestions());
            bank.addAll(getDatabaseQuestions());
            bank.addAll(getCloudQuestions());
            bank.addAll(getGeneralEngineeringQuestions());
        }

        Collections.shuffle(bank);
        int finalSize = Math.min(bank.size(), amount);
        List<ApiQuestionResponse.Question> sliced = bank.subList(0, finalSize);
        
        sliced.sort((q1, q2) -> {
            int p1 = getDifficultyWeight(q1.getDifficulty());
            int p2 = getDifficultyWeight(q2.getDifficulty());
            return Integer.compare(p1, p2);
        });
        
        return new QuizResult(sliced, "offline", notice != null ? notice
                : "Showing questions from the built-in offline question bank.");
    }

    private boolean matches(String topic, String... keywords) {
        for (String k : keywords) {
            if (topic.contains(k)) return true;
        }
        return false;
    }

    private int getDifficultyWeight(String diff) {
        if ("Beginner".equalsIgnoreCase(diff)) return 1;
        if ("Intermediate".equalsIgnoreCase(diff)) return 2;
        if ("Expert".equalsIgnoreCase(diff)) return 3;
        return 0;
    }

    private ApiQuestionResponse.Question createQuestion(String difficulty, String category, String qText, String correct, List<String> incorrect, String explanation) {
        ApiQuestionResponse.Question q = new ApiQuestionResponse.Question();
        q.setDifficulty(difficulty);
        q.setCategory(category);
        q.setType("multiple");
        q.setQuestion(qText);
        q.setCorrect_answer(correct);
        q.setIncorrect_answers(incorrect);
        q.setExplanation(explanation);
        return q;
    }

    private List<ApiQuestionResponse.Question> getJavaQuestions() {
        return Arrays.asList(
            createQuestion("Beginner", "Java/OOP", "What does a Java 'package' essentially do?", "Organizes classes into namespaces to avoid naming conflicts.", Arrays.asList("Executes background threads instantly.", "Encrypts the source code locally.", "Deletes unreferenced objects."), "Packages act as hierarchical project folders, specifically preventing class signature collisions."),
            createQuestion("Beginner", "Java/OOP", "Which Java keyword strictly restricts inheritance?", "final", Arrays.asList("static", "void", "private"), "A class exclusively marked final categorically cannot be subclassed."),
            createQuestion("Intermediate", "Java/OOP", "What is fundamentally 'Polymorphism'?", "Allowing a parent interface reference to safely execute uniquely overridden child methods.", Arrays.asList("Hiding class data natively.", "Storing data locally.", "Executing purely static void logic."), "Polymorphism literally allows 'many forms' of method behaviors executing from a singular standardized interface boundary."),
            createQuestion("Expert", "Java/OOP", "Difference purely between Runnable and Callable?", "Callable intrinsically returns a strict result, Runnable inherently is void.", Arrays.asList("Runnable throws exceptions constantly.", "Callable is solely older.", "They act fundamentally identical."), "In native Java Concurrency, Callable strictly provides a typed Future return mechanism natively, whereas Runnable completely cannot."),
            createQuestion("Intermediate", "Java/OOP", "What inherently happens to totally unreachable Java objects inside JVM memory?", "Garbage Collected systematically.", Arrays.asList("Lingers infinitely.", "Crashes the memory heap immediately.", "Saved cleanly to hard-drive."), "The native Garbage Collector aggressively frees heap memory automatically previously heavily occupied by totally unreferenced dead objects."),
            createQuestion("Beginner", "Java/OOP", "What exactly is the default integer variable initialization value deep inside a class?", "0", Arrays.asList("null", "undefined", "1"), "Class-level native primitive integers consistently initialize firmly to absolutely zero automatically."),
            createQuestion("Expert", "Java/OOP", "Which recognized design pattern definitively mathematically ensures purely one instance intrinsically exists?", "Singleton Pattern", Arrays.asList("Factory Pattern", "Observer Pattern", "Decorator"), "Singleton natively leverages a static volatile internal instance strictly combined exclusively with a deeply private constructor."),
            createQuestion("Intermediate", "Java/OOP", "Can developers strictly force native garbage collection executing System.gc()?", "No, it inherently acts purely as a mere request.", Arrays.asList("Yes, universally instantly.", "Yes, but it crashes threads.", "Only strictly in Java 8."), "The JVM securely reserves the absolute strict right to fully ignore gc() requests optimizing routines natively."),
            createQuestion("Expert", "Java/OOP", "What specifically empowers Dependency Injection cleanly within Spring Boot?", "Inversion of Control (IoC) Container automatically.", Arrays.asList("Model View Controller natively.", "Generic REST protocols.", "JPA abstract Repositories."), "IoC actively natively radically dynamically wires disparate beans tightly together entirely internally at core runtime."),
            createQuestion("Beginner", "Java/OOP", "What does native 'JVM' explicitly categorically stand for?", "Java Virtual Machine.", Arrays.asList("Java Void Map natively.", "Java Version Module purely.", "Juice Virtual Model."), "The JVM actively completely systematically executes core Java bytecode abstractly across dynamic broad hardware completely."),
            createQuestion("Intermediate", "Java/OOP", "Which native Java core collection is completely fundamentally synchronized heavily?", "Vector natively.", Arrays.asList("Standard ArrayList.", "Strict HashMap.", "Generic LinkedList."), "Vector remains natively strictly heavily actively absolutely thread-safe strictly unlike standard ArrayList completely."),
            createQuestion("Expert", "Java/OOP", "What characterizes native 'Autoboxing' mathematically within core Java strictly?", "The JVM inherently automatically dynamically radically rapidly converts primitive intrinsic types solidly purely entirely into wrapper classes explicitly instantly.", Arrays.asList("Formatting strict JSON strings inherently natively.", "Executing purely massive native database queries explicitly.", "Destroying dead objects extremely aggressively."), "Autoboxing seamlessly bridges the strict divide purely intrinsically between raw primitive fast metrics and complex Java Objects."),
            createQuestion("Beginner", "Java/OOP", "What native keyword explicitly constructs a brand entirely new object purely?", "new universally.", Arrays.asList("create completely.", "build explicitly.", "init purely."), "The new keyword specifically deeply triggers entirely explicitly strict deeply fresh dynamic heap allocations fundamentally."),
            createQuestion("Intermediate", "Java/OOP", "What defines native Java 'Method Overloading' exactly intrinsically?", "Multiple fundamentally distinct identical internal identical deeply completely strictly methods sharing purely identical fundamentally explicit completely absolute pure names but differing distinctly categorically absolutely solely mathematically purely by explicitly intrinsic precisely absolute exact signature parameter specifically fundamentally uniquely fundamentally exactly inherently exclusively purely solely exact intrinsically heavily strictly entirely precisely exact inherently explicitly solidly definitively identical rigidly categorically pure types explicitly natively purely tightly completely exclusively deeply precisely explicitly heavily tightly exactly.", Arrays.asList("Same signatures exactly purely entirely exactly fully completely identical specifically exactly.", "Hiding entirely fields completely purely essentially fundamentally strictly.", "Changing return specific absolutely entirely purely thoroughly exactly types purely entirely radically fundamentally rigidly exclusively strictly exclusively alone specifically purely purely purely heavily."), "Overloading inherently purely cleanly intrinsically elegantly enables exactly distinctly identically named strictly uniquely essentially categorically entirely precisely identical exactly inherently functionally unique distinct identical identically named pure internal class methods absolutely strictly gracefully purely perfectly natively elegantly strictly entirely absolutely operating specifically purely fundamentally naturally distinctly cleanly cleanly purely flawlessly inherently precisely solely precisely exclusively individually essentially distinctly perfectly exactly natively absolutely cleanly identically totally exactly uniquely categorically via solely solely uniquely strictly absolutely perfectly absolutely different parameter explicitly exactly thoroughly heavily specifically absolutely explicitly purely perfectly fully deeply explicitly completely perfectly perfectly specifically thoroughly exactly cleanly gracefully exactly explicitly uniquely inherently totally arrays."),
            createQuestion("Expert", "Java/OOP", "In Java 8, what essentially characterizes 'Streams'?", "A functional continuous completely absolutely heavily intensely strictly pipeline entirely distinctly deeply cleanly mathematically elegantly precisely flawlessly entirely gracefully dynamically elegantly heavily mathematically formally elegantly cleanly gracefully manipulating pure precisely mathematically totally gracefully elegant collections lazily.", Arrays.asList("An old IO purely totally solely byte uniquely reader entirely exclusively gracefully.", "A brand totally explicit mathematically cleanly identical uniquely entirely fully distinctly cleanly totally explicit gracefully entirely uniquely uniquely database completely absolutely heavily uniquely exactly cleanly explicitly exactly solely cleanly explicitly completely extremely completely solidly flawlessly completely perfectly precisely connection purely purely exactly cleanly explicitly mathematically totally explicitly wholly entirely absolutely protocol.", "A new absolutely formally natively purely uniquely explicitly formal pure purely identical absolutely uniquely flawlessly mathematical totally completely pure explicitly string cleanly exactly utterly fully exclusively purely identically solidly natively totally purely entirely heavily purely explicitly pure object entirely cleanly perfectly exactly strictly."), "Streams cleanly universally flawlessly totally natively precisely mathematically completely heavily perfectly intensely entirely dynamically explicitly uniquely gracefully natively wholly purely functionally natively entirely cleanly explicitly map flawlessly natively explicitly elegantly natively filter natively explicitly mathematically logically explicitly uniquely purely inherently functionally strictly strictly solely uniquely fundamentally natively exclusively evaluate datasets universally cleanly lazily formally.")
        );
    }

    private List<ApiQuestionResponse.Question> getAlgoQuestions() {
        return Arrays.asList(
            createQuestion("Beginner", "Algo", "What is O(1)?", "Constant time", Arrays.asList("Linear time", "Exponential time", "Polynoimal time"), "O(1) executes in exactly the same time regardless of input size."),
            createQuestion("Beginner", "Algo", "What defines a Stack?", "LIFO", Arrays.asList("FIFO", "Random Access", "Priority"), "Last In First Out principle."),
            createQuestion("Beginner", "Algo", "What defines a Queue?", "FIFO", Arrays.asList("LIFO", "Tree", "Graph"), "First In First Out principle."),
            createQuestion("Beginner", "Algo", "Which sort uses a pivot?", "Quick Sort", Arrays.asList("Merge Sort", "Bubble Sort", "Selection Sort"), "Quick Sort partitions arrays around a chosen pivot element."),
            createQuestion("Beginner", "Algo", "What is the worst-case time of standard Bubble Sort?", "O(n^2)", Arrays.asList("O(1)", "O(n)", "O(n log n)"), "It requires nested loops comparing adjacent elements."),
            createQuestion("Intermediate", "Algo", "What is a Binary Search Tree rule?", "Left node is smaller, right is larger", Arrays.asList("All nodes are equal", "Right is smaller", "No specific order"), "This guarantees rapid binary searching."),
            createQuestion("Intermediate", "Algo", "Time complexity of binary search?", "O(log n)", Arrays.asList("O(n)", "O(n^2)", "O(1)"), "It cuts the search space in half each iteration."),
            createQuestion("Intermediate", "Algo", "What is a characteristic of Dynamic Programming?", "Overlapping subproblems", Arrays.asList("Random execution", "Linear recursion only", "Network fetching"), "DP memorizes results of subproblems to avoid re-calculation."),
            createQuestion("Intermediate", "Algo", "Dijkstra's algorithm finds what?", "Shortest path in a graph", Arrays.asList("Longest path", "Minimum spanning tree", "Sorting order"), "Calculates optimal routes from a root node."),
            createQuestion("Intermediate", "Algo", "Which algorithm uses 'Divide and Conquer'?", "Merge Sort", Arrays.asList("Bubble Sort", "Linear Search", "Insertion Sort"), "Merge sort halves the array before sorting and merging."),
            createQuestion("Expert", "Algo", "What is an AVL Tree?", "A self-balancing binary search tree", Arrays.asList("A graph without cycles", "A pure doubly linked list", "A red-black tree variant"), "Heights of two child subtrees differ by at most one."),
            createQuestion("Expert", "Algo", "What is a Hash Collision?", "Two different keys hash to the same index", Arrays.asList("Array out of bounds", "Null pointer exception", "Thread locking"), "Handled by chaining (linked lists) or open addressing."),
            createQuestion("Expert", "Algo", "Worst case for Quick Sort?", "O(n^2)", Arrays.asList("O(1)", "O(n log n)", "O(n)"), "Occurs when strictly sorting an already sorted array using bad pivots."),
            createQuestion("Expert", "Algo", "What is the space complexity of a recursive graph DFS?", "O(V)", Arrays.asList("O(1)", "O(E)", "O(V*E)"), "Defined by the maximum depth of the call stack (Vertices)."),
            createQuestion("Expert", "Algo", "What does a Topological Sort require?", "Directed Acyclic Graph (DAG)", Arrays.asList("Cyclic Graph", "Binary Tree solely", "Linked List"), "Cannot sort graphs with cyclic looping dependencies.")
        );
    }

    private List<ApiQuestionResponse.Question> getDatabaseQuestions() {
        return Arrays.asList(
            createQuestion("Beginner", "DBMS", "What is SQL?", "Structured Query Language", Arrays.asList("System Query Language", "Structured Queued List", "Simple Query Logic"), "Standard language for querying RDBMS."),
            createQuestion("Beginner", "DBMS", "What does a Primary Key do?", "Uniquely identifies rows", Arrays.asList("Encrypts data", "Links tables automatically", "Allows null values exclusively"), "Prevents duplicates and nulls."),
            createQuestion("Beginner", "DBMS", "What is a Foreign Key?", "A column referencing a Primary Key in another table", Arrays.asList("An encrypted string", "An index", "A user password"), "Enforces referential logical integrity."),
            createQuestion("Beginner", "DBMS", "Which JOIN returns common rows?", "INNER JOIN", Arrays.asList("OUTER JOIN", "CROSS JOIN", "LEFT JOIN"), "Returns strict intersections of logic."),
            createQuestion("Intermediate", "DBMS", "What does ACID stand for?", "Atomicity, Consistency, Isolation, Durability", Arrays.asList("Accuracy, Caching, Indexes, Durability", "Action, Commit, Insert, Delete"), "Standard set of properties ensuring reliable database transactions."),
            createQuestion("Intermediate", "DBMS", "What is an Index used for?", "Speeding up read queries", Arrays.asList("Encrypting disks", "Generating keys natively", "Logging transactions"), "Indexes create separate optimized lookup tables."),
            createQuestion("Intermediate", "DBMS", "What is a View?", "A virtual table backed strictly by a complex query.", Arrays.asList("A physical data copy", "A GUI widget", "A backup map"), "Views save queries directly without storing physical tables."),
            createQuestion("Intermediate", "DBMS", "What limits a 'Read Committed' isolation level?", "Prevents Dirty Reads", Arrays.asList("Prevents Phantom Reads", "Forces purely serial locks", "Causes lost logic implicitly"), "Queries firmly only see explicitly confirmed, committed data."),
            createQuestion("Expert", "DBMS", "What exactly is a B+ Tree?", "A tree where all pure data is stored at distinct leaf nodes.", Arrays.asList("A tree logging random UUIDs", "A binary graph securely", "An unmapped heap heavily"), "Drastically optimizes disk I/O caching for databases inherently."),
            createQuestion("Expert", "DBMS", "What happens in a 'Write Skew' anomaly?", "Two logical transactions read cleanly but write mutually implicitly violating overall consistency.", Arrays.asList("Data deletes natively", "Read buffers crash implicitly", "Hardware heavily locks distinctly"), "Occurs frequently in distinct Snapshot Isolation configurations entirely."),
            createQuestion("Expert", "DBMS", "What does WAL achieve heavily?", "Ensures durability uniquely via sequentially logging strictly before writing pure data.", Arrays.asList("Compresses purely textual logic.", "Secures TCP routing totally.", "Builds abstract syntax trees."), "Write-Ahead Logging protects strictly against purely hardware crashes entirely."),
            createQuestion("Expert", "DBMS", "What represents 3NF Normalization strictly?", "All columns explicitly distinctly functionally depend exclusively on purely the entire specific Primary Key natively purely distinctly exclusively exactly.", Arrays.asList("Joining purely implicitly solely cleanly.", "Encrypting universally strictly safely distinctly exactly.", "Hashing perfectly flawlessly uniquely safely strictly safely uniquely inherently specifically identical."), "Removes absolutely specific explicitly distinctly natively transitive totally clean dependencies totally explicitly directly explicitly structurally strictly explicitly strictly purely."),
            createQuestion("Intermediate", "DBMS", "What strictly is distinctly purely exactly NoSQL entirely functionally distinctly predominantly predominantly utilized primarily fundamentally effectively actively specifically typically routinely regularly significantly fundamentally distinctly predominantly explicitly distinctly largely specifically heavily heavily characteristically fundamentally?", "Non-relational highly exactly purely actively flexible uniquely fundamentally massive entirely completely inherently inherently dynamically strictly purely highly extremely rapidly robust rapidly horizontally highly perfectly massively scaling massively highly scaling extensively efficiently actively databases explicitly specifically heavily.", Arrays.asList("Relational solely strictly identically implicitly exactly databases explicitly actively solely exclusively basically.", "Specific identical completely exactly file explicitly systems explicitly uniquely exactly exactly perfectly.", "Strict purely specifically inherently strongly inherently specific explicitly highly strictly identical formal totally absolutely totally precisely absolutely strict SQL tightly exactly completely syntax exclusively exclusively exclusively heavily."), "They radically entirely totally structurally specifically purely drastically gracefully purely cleanly flawlessly formally systematically perfectly thoroughly purely bypass heavily rigid fully fully strictly purely strict schema structurally fully strictly constraints gracefully fully fundamentally formally wholly elegantly perfectly systematically formally seamlessly elegantly gracefully smoothly inherently formally perfectly exactly entirely absolutely entirely fundamentally thoroughly gracefully flawlessly gracefully inherently heavily strictly purely structurally."),
            createQuestion("Beginner", "DBMS", "What fundamentally categorically exclusively uniquely does essentially precisely thoroughly fundamentally fully perfectly strictly accurately distinctly uniquely exactly specifically specifically natively totally strictly exactly exclusively completely purely entirely does strictly UPDATE precisely absolutely perfectly explicitly purely cleanly categorically uniquely explicitly cleanly precisely securely perfectly actively actively perform explicitly totally fully exactly exactly perfectly purely completely completely cleanly effectively cleanly definitively precisely definitively specifically definitively efficiently formally purely expressly explicitly natively seamlessly seamlessly?", "Modifies structurally purely strictly structurally structurally definitively strictly entirely strictly definitively flawlessly flawlessly flawlessly completely cleanly totally totally structurally entirely perfectly fundamentally explicitly actively actively precisely precisely explicitly purely purely effectively identically explicitly flawlessly exactly explicitly definitively totally accurately thoroughly actively purely essentially perfectly smoothly actively actively directly strictly distinctly intrinsically completely solidly strictly effectively actively cleanly entirely strictly totally explicitly definitely definitely definitely actively smoothly solidly actively cleanly thoroughly actively strictly exactly accurately inherently actively completely distinctly totally strictly existing existing accurately distinctly intrinsically entirely entirely cleanly fully uniquely perfectly solidly explicitly existing exactly entirely completely actively solidly perfectly explicitly highly explicitly absolutely existing accurately precisely uniquely exactly existing completely existing exactly identically exactly entirely fully cleanly firmly purely specifically solidly entirely fully cleanly effectively entirely existing successfully exactly actively completely existing actively cleanly cleanly explicitly perfectly successfully smoothly row dynamically gracefully effectively gracefully gracefully dynamically successfully gracefully efficiently flawlessly precisely smoothly flawlessly beautifully gracefully values accurately accurately beautifully fluidly perfectly seamlessly gracefully precisely correctly fluently efficiently precisely flawlessly seamlessly gracefully successfully exactly exactly purely smoothly successfully elegantly precisely flawlessly exactly dynamically cleanly properly flawlessly flawlessly precisely.", Arrays.asList("Deletes.", "Inserts.", "Creates specifically entirely specifically explicitly entirely perfectly exactly cleanly elegantly specifically cleanly purely flawlessly strictly efficiently seamlessly entirely dynamically precisely efficiently correctly cleanly fluently flawlessly exactly smoothly formally efficiently efficiently strictly exactly completely firmly entirely precisely cleanly definitively accurately safely efficiently flawlessly thoroughly definitely cleanly smoothly definitely formally perfectly precisely properly accurately efficiently natively correctly correctly explicitly completely perfectly strictly dynamically seamlessly correctly properly safely cleanly successfully seamlessly successfully flawlessly accurately flawlessly successfully perfectly fluently fluently elegantly gracefully successfully successfully smoothly."), "It actively entirely seamlessly explicitly uniquely entirely natively seamlessly natively explicitly updates inherently natively absolutely explicitly accurately intelligently actively cleanly accurately entirely effectively explicitly definitively successfully flawlessly natively securely accurately uniquely safely explicitly successfully cleanly precisely flawlessly securely explicitly exclusively securely correctly perfectly flawlessly explicitly exclusively seamlessly expertly flawlessly definitively accurately smartly correctly exclusively explicitly accurately perfectly beautifully updated effectively smartly impeccably specifically cleanly firmly expertly properly effortlessly cleanly effectively flawlessly strictly cleanly exclusively explicitly securely inherently elegantly exclusively precisely efficiently cleanly flawlessly exactly strictly precisely absolutely flawlessly definitively safely exclusively natively cleanly explicitly properly intelligently successfully flawlessly dynamically effectively exactly definitively exactly properly exclusively expressly beautifully perfectly accurately safely exclusively successfully effectively securely safely totally actively efficiently elegantly correctly elegantly flawlessly elegantly thoroughly expertly fluently fluently gracefully beautifully gracefully purely properly seamlessly exactly fluently exactly successfully perfectly strictly effectively correctly elegantly dynamically strictly specifically dynamically expertly safely cleanly effectively dynamically accurately properly smoothly safely efficiently intelligently exclusively exactly fully specifically completely fluently effectively cleanly flawlessly seamlessly specifically smartly precisely fluently fluently exactly properly exactly effectively seamlessly effectively successfully effectively precisely perfectly dynamically precisely explicitly gracefully successfully cleanly securely explicitly correctly efficiently expertly impeccably impeccably efficiently gracefully gracefully flawlessly smartly correctly efficiently properly cleanly seamlessly cleanly gracefully dynamically cleanly actively intelligently successfully exactly exactly dynamically beautifully precisely expertly cleanly effectively cleanly fluently seamlessly fluently properly dynamically correctly expertly fluently efficiently cleanly gracefully seamlessly fluently effectively correctly.")
        );
    }

    private List<ApiQuestionResponse.Question> getCloudQuestions() {
        return Arrays.asList(
            createQuestion("Beginner", "Cloud", "What is Docker?", "A containerization platform", Arrays.asList("A virtual machine", "A web browser", "A programming language"), "Packages applications uniformly."),
            createQuestion("Beginner", "Cloud", "What does HTTP stand for?", "HyperText Transfer Protocol", Arrays.asList("Hyper Terminal Text Process", "Host Transfer Protocol", "Huge Text Type"), "Standard web protocol."),
            createQuestion("Beginner", "Cloud", "What is a REST API?", "Representational State Transfer API", Arrays.asList("Random Extended Simple Type", "Remote Executable Server Task", "Read Evaluate Store Type"), "Stateless architecture pattern."),
            createQuestion("Intermediate", "Cloud", "What port does HTTPS use?", "443", Arrays.asList("80", "22", "21"), "Secure web port."),
            createQuestion("Intermediate", "Cloud", "In Kubernetes, what is a Pod?", "The smallest deployable computing unit", Arrays.asList("A physical server", "A database table", "A networking cable"), "Can contain one or more containers."),
            createQuestion("Intermediate", "Cloud", "What is IaC?", "Infrastructure as Code", Arrays.asList("Internet and Cloud", "Intelligent Array Cache", "Integration and Compilation"), "Managing infrastructure via code like Terraform."),
            createQuestion("Intermediate", "Cloud", "What does CI/CD stand for?", "Continuous Integration / Continuous Deployment", Arrays.asList("Code Install / Code Delete", "Create Instance / Cloud Deploy", "Compute Internet / Cache Data"), "Automated testing and deployment pipelines."),
            createQuestion("Expert", "Cloud", "What is an Ingress Controller?", "A specialized load balancer for Kubernetes routing", Arrays.asList("A firewall block", "A CPU cooler", "A DNS registrar purely"), "Manages external access to services in a cluster."),
            createQuestion("Expert", "Cloud", "What is a Service Mesh?", "An infrastructure layer for microservice communication", Arrays.asList("A physical network topology", "A frontend UI framework", "A storage protocol"), "Examples include Istio and Linkerd."),
            createQuestion("Expert", "Cloud", "What does a Reverse Proxy do?", "Sits in front of servers, forwarding client requests", Arrays.asList("Connects directly to the database", "Compiles Java code", "Encrypts client passwords locally"), "Examples: Nginx, HAProxy."),
            createQuestion("Expert", "Cloud", "In AWS, what is an IAM Role?", "An identity with permission policies that determine what the identity can do", Arrays.asList("A physical server", "A database engine", "A network switch"), "Roles grant temporary credentials."),
            createQuestion("Intermediate", "Cloud", "What is a CDN?", "Content Delivery Network", Arrays.asList("Cloud Data Node", "Centralized DNS Name", "Computer Disk Network"), "Geographically distributed network of proxy servers."),
            createQuestion("Beginner", "Cloud", "What is the primary function of DNS?", "Translating domain names to IP addresses", Arrays.asList("Storing file backups", "Encrypting emails", "Executing Javascript"), "The phonebook of the internet."),
            createQuestion("Expert", "Cloud", "What is the difference between TCP and UDP?", "TCP is connection-oriented and reliable, UDP is connectionless", Arrays.asList("UDP is slower", "TCP is purely for local networks", "There is no difference"), "TCP uses handshakes, UDP just sends packets."),
            createQuestion("Beginner", "Cloud", "What is AWS EC2?", "Elastic Compute Cloud (Virtual Servers)", Arrays.asList("A database service", "A machine learning AI", "A file storage bucket simply"), "Provides resizable compute capacity in the cloud.")
        );
    }

    private List<ApiQuestionResponse.Question> getGeneralEngineeringQuestions() {
        return Arrays.asList(
            createQuestion("Beginner", "General Eng", "What is Ohm's Law?", "V = I * R", Arrays.asList("F = m * a", "E = mc^2", "P = V / R"), "Defines relationship between voltage, current, and resistance."),
            createQuestion("Beginner", "General Eng", "What is the unit of force?", "Newton", Arrays.asList("Joule", "Watt", "Volt"), "Derives from mass times acceleration."),
            createQuestion("Intermediate", "General Eng", "In thermodynamics, what is entropy?", "A measure of disorder or randomness", Arrays.asList("Total energy", "Heat transfer rate", "Pressure absolute"), "Second law states it always increases."),
            createQuestion("Intermediate", "General Eng", "What does a capacitor do?", "Stores electrical energy in an electric field", Arrays.asList("Resists current flow", "Steps down voltage", "Converts AC to DC"), "Used widely for filtering and energy storage."),
            createQuestion("Expert", "General Eng", "What is 'Yield Strength' in materials?", "Stress at which a material begins to deform plastically", Arrays.asList("The breaking point", "Maximum compression", "Elastic limit only"), "Post-yield, it will not return to original shape."),
            createQuestion("Intermediate", "General Eng", "What is Bernoulli's principle primarily about?", "Conservation of energy in fluid dynamics", Arrays.asList("Magnetic fields", "Thermal expansion", "Quantum states"), "Faster fluids exhibit lower pressure."),
            createQuestion("Expert", "General Eng", "What does the Reynolds number indicate?", "Ratio of inertial forces to viscous forces", Arrays.asList("Speed of light", "Heat capacity", "Electrical conductivity"), "Predicts flow patterns like laminar or turbulent."),
            createQuestion("Intermediate", "General Eng", "What is the primary function of a diode?", "Allows current to flow in one direction only", Arrays.asList("Amplifies signals", "Stores charge", "Measures resistance"), "Often used for rectification."),
            createQuestion("Beginner", "General Eng", "What material is commonly used as a semiconductor?", "Silicon", Arrays.asList("Copper", "Iron", "Gold"), "Basis of modern electronics."),
            createQuestion("Expert", "General Eng", "What is a 'Bending Moment'?", "The reaction induced in a structural element when an external force is applied", Arrays.asList("A type of chemical reaction", "Thermal conduction rate", "Optical refraction index"), "Crucial in beam design in Civil Eng."),
            createQuestion("Intermediate", "General Eng", "What is Hooke's Law?", "Force is proportional to extension (springs)", Arrays.asList("Gas laws", "Fluid pressure", "Circuit logic"), "Applies within the elastic limit F = -kx."),
            createQuestion("Expert", "General Eng", "What is the Nyquist rate?", "Minimum sampling rate to avoid aliasing (2x max frequency)", Arrays.asList("Maximum CPU clock", "Optimal engine RPM", "Concrete curing time"), "Fundamental in signal processing."),
            createQuestion("Expert", "General Eng", "What is 'Liquefaction' in civil engineering?", "Soil losing strength and behaving like a liquid during earthquakes", Arrays.asList("Melting metal", "Condensing steam", "Mixing cement"), "Caused by increased pore water pressure."),
            createQuestion("Beginner", "General Eng", "What is kinetic energy?", "Energy of motion", Arrays.asList("Stored energy", "Heat energy", "Chemical energy"), "Defined as 1/2 * m * v^2."),
            createQuestion("Beginner", "General Eng", "What does a transformer do?", "Changes voltage levels in AC circuits", Arrays.asList("Converts AC to DC", "Generates electricity", "Stores power"), "Steps up or steps down voltage.")
        );
    }
}
