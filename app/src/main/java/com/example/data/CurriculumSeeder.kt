package com.example.data

import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.tasks.await

/**
 * Admin-invoked Firestore initializer that writes all 8 official AIET categories and flagship courses
 * across every requested track directly into Firestore so nothing is hardcoded into the UI.
 */
object CurriculumSeeder {

    private data class SeedCategory(
        val id: String,
        val name: String,
        val description: String,
        val iconKey: String,
        val sortOrder: Int,
        val courseCount: Int
    )

    private data class SeedCourse(
        val id: String,
        val categoryId: String,
        val categoryName: String,
        val title: String,
        val shortCode: String,
        val description: String,
        val duration: String,
        val level: CourseLevel,
        val feeInr: Int,
        val featured: Boolean,
        val popular: Boolean,
        val syllabus: List<String>,
        val outcomes: List<String>
    )

    suspend fun seedAll(db: FirebaseFirestore, adminUid: String, adminName: String): Int {
        val instructor = adminName.ifBlank { "AIET Senior Faculty" }
        val categories = listOf(
            SeedCategory(
                "cat_basic",
                "Basic Computer Courses",
                "CCA, DCA, ADCA, MDCA, MS Office (Word, Excel, PowerPoint), Internet, Fundamentals & Typing.",
                "computer", 1, 12
            ),
            SeedCategory(
                "cat_programming",
                "Programming & Coding",
                "C, C++, Java, Python, JavaScript, PHP, HTML, CSS, SQL, DSA, OOP & Competitive Programming.",
                "code", 2, 12
            ),
            SeedCategory(
                "cat_web",
                "Web Development",
                "Frontend, Backend, Full Stack, React.js, Node.js, Next.js, PHP & MySQL, WordPress & APIs.",
                "web", 3, 12
            ),
            SeedCategory(
                "cat_ai",
                "Artificial Intelligence",
                "Intro to AI, Generative AI, Prompt Engineering, Google Gemini, ChatGPT, ML, Deep Learning & Automation.",
                "ai", 4, 10
            ),
            SeedCategory(
                "cat_devops",
                "DevOps & Cloud",
                "Linux Admin, Git & GitHub, Docker, Kubernetes, OpenShift, Jenkins, CI/CD, Ansible, Terraform, AWS, Azure & GCP.",
                "cloud", 5, 13
            ),
            SeedCategory(
                "cat_hardware",
                "Hardware & Networking",
                "Computer Hardware, Assembly, Laptop Repair, CCNA, Routing & Switching, TCP/IP, DNS/DHCP & Firewalls.",
                "hardware", 6, 12
            ),
            SeedCategory(
                "cat_server",
                "Server Administration",
                "Linux & Windows Server, Active Directory, DNS/DHCP Server, Apache, Nginx, VMware, Hyper-V & Backups.",
                "server", 7, 14
            ),
            SeedCategory(
                "cat_advanced",
                "Advanced Technologies",
                "Cybersecurity, Ethical Hacking, Cloud Computing, DBA, Data Analytics, Power BI, IoT, QA Testing & IT Support.",
                "security", 8, 10
            )
        )

        // Batch 1: Categories MUST commit first so course rules' exists(category) passes
        val catBatch = db.batch()
        categories.forEach { cat ->
            catBatch.set(
                db.collection("categories").document(cat.id),
                mapOf(
                    "name" to cat.name,
                    "description" to cat.description,
                    "iconKey" to cat.iconKey,
                    "sortOrder" to cat.sortOrder,
                    "courseCount" to cat.courseCount,
                    "status" to "PUBLISHED",
                    "createdBy" to adminUid,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
        }
        catBatch.commit().await()

        val courses = listOf(
            // Category 1: Basic Computer Courses
            SeedCourse(
                "crs_adca", "cat_basic", "Basic Computer Courses",
                "ADCA – Advanced Diploma in Computer Application", "ADCA",
                "Comprehensive 12-month career diploma covering Computer Fundamentals, MS Office (Word, Excel, PowerPoint), Tally & Accounting basics, Internet & Email, DTP, and Web Basics.",
                "12 Months", CourseLevel.BEGINNER, 4999, true, true,
                listOf("Computer Fundamentals & OS", "MS Word & Document Automation", "MS Excel Formulas, Charts & PivotTables", "MS PowerPoint & Business Presentations", "Internet, Email & Cyber Hygiene", "HTML Basics & Practical Capstone"),
                listOf("Operate office productivity suites confidently", "Build automated Excel reports and dashboards", "Earn an industry-recognized ADCA diploma certificate")
            ),
            SeedCourse(
                "crs_dca", "cat_basic", "Basic Computer Courses",
                "DCA – Diploma in Computer Application", "DCA",
                "Job-ready 6-month foundation diploma covering CCA essentials, Computer Fundamentals, MS Office Suite, Internet & Email, and high-speed Typing Practice.",
                "6 Months", CourseLevel.BEGINNER, 2499, false, true,
                listOf("Computer Hardware & Windows Essentials", "Microsoft Word & Formatting", "Microsoft Excel Spreadsheets", "PowerPoint Presentations & Email", "Touch Typing & Digital Office Workflow"),
                listOf("Master daily computer and office operations", "Achieve accurate touch typing speed", "Prepare for government and corporate clerical exams")
            ),
            SeedCourse(
                "crs_msoffice", "cat_basic", "Basic Computer Courses",
                "MS Office Complete (Word, Excel & PowerPoint)", "MS-OFF",
                "Focused practical mastery of Microsoft Word, Advanced Excel (VLOOKUP, XLOOKUP, Macros), and executive PowerPoint decks with real office templates.",
                "8 Weeks", CourseLevel.BEGINNER, 1299, false, false,
                listOf("Word Mail Merge & Professional Reports", "Excel Functions, PivotTables & Dashboards", "PowerPoint Visual Storytelling", "Cloud Sharing & PDF Export"),
                listOf("Analyze business spreadsheets rapidly", "Design crisp presentations and documents")
            ),

            // Category 2: Programming & Coding
            SeedCourse(
                "crs_python", "cat_programming", "Programming & Coding",
                "Python Programming & Automation", "PY-101",
                "Master Python from zero to production: syntax, OOP, file handling, APIs, SQL integration, and automation scripts with real coding exercises.",
                "12 Weeks", CourseLevel.BEGINNER, 2999, true, true,
                listOf("Python Syntax, Variables & Control Flow", "Functions, Lists, Dicts & Comprehensions", "Object-Oriented Programming (OOP)", "Working with JSON, REST APIs & SQLite", "Automation Scripting & Capstone App"),
                listOf("Write clean, modular Python code", "Automate repetitive tasks and consume APIs", "Prepare for AI, Data Analytics, and Backend tracks")
            ),
            SeedCourse(
                "crs_java_dsa", "cat_programming", "Programming & Coding",
                "Java, OOP & Data Structures (DSA)", "JAVA-DSA",
                "Deep dive into Java programming, Object-Oriented Programming principles, Arrays, Linked Lists, Trees, Graphs, Dynamic Programming, and Competitive Programming.",
                "16 Weeks", CourseLevel.INTERMEDIATE, 3999, true, true,
                listOf("Core Java & JVM Architecture", "OOP Pillars & Design Patterns", "Linear Data Structures & Recursion", "Trees, Heaps & Graph Algorithms", "Dynamic Programming & Interview Prep"),
                listOf("Solve algorithmic coding interviews systematically", "Architect maintainable object-oriented software")
            ),
            SeedCourse(
                "crs_cpp_sql", "cat_programming", "Programming & Coding",
                "C, C++ Programming & SQL Databases", "CPP-SQL",
                "Build rock-solid systems foundations with C pointers & memory, modern C++ STL, and relational database design with SQL queries and joins.",
                "10 Weeks", CourseLevel.BEGINNER, 1999, false, false,
                listOf("C Fundamentals, Pointers & Memory", "C++ Classes, Templates & STL", "SQL DDL/DML, Joins & Indexing", "Database Normalization Mini-Project"),
                listOf("Understand low-level memory and performance", "Query and model relational SQL databases")
            ),

            // Category 3: Web Development
            SeedCourse(
                "crs_fullstack", "cat_web", "Web Development",
                "Full Stack Web Development (React, Node & Next.js)", "FSWD",
                "End-to-end modern web engineering covering HTML, CSS, JavaScript, Responsive Design, React.js, Next.js, Node.js, REST API Development, and deployment.",
                "20 Weeks", CourseLevel.INTERMEDIATE, 5999, true, true,
                listOf("HTML5, Modern CSS Grid/Flexbox & Responsive Design", "Modern JavaScript (ES6+) & Async Patterns", "React.js Components, Hooks & State", "Node.js, Express & REST API Security", "Next.js SSR & Production Deployment"),
                listOf("Build and deploy full-stack responsive web applications", "Design secure REST APIs and database integrations")
            ),
            SeedCourse(
                "crs_php_wp", "cat_web", "Web Development",
                "PHP, MySQL & WordPress Web Projects", "PHP-WP",
                "Create dynamic business websites, custom WordPress themes/plugins, and PHP + MySQL portals ready for freelance and agency work.",
                "10 Weeks", CourseLevel.BEGINNER, 2499, false, false,
                listOf("PHP Server-Side Fundamentals", "MySQL CRUD & Secure Prepared Statements", "WordPress Architecture & Custom Themes", "Live Client Website Launch"),
                listOf("Deliver complete business sites with WordPress & PHP", "Manage MySQL backends safely")
            ),

            // Category 4: Artificial Intelligence
            SeedCourse(
                "crs_genai", "cat_ai", "Artificial Intelligence",
                "Generative AI, Google Gemini & Prompt Engineering", "GEN-AI",
                "Hands-on program covering Introduction to AI, Generative AI, Prompt Engineering frameworks, Google Gemini, ChatGPT workflows, AI Tools, and AI App Development.",
                "10 Weeks", CourseLevel.BEGINNER, 3499, true, true,
                listOf("Foundations of AI & Large Language Models", "Structured Prompt Engineering Techniques", "Building Apps with Google Gemini API", "AI Automation Workflows & Agentic Tools", "Responsible AI & Capstone Assistant"),
                listOf("Engineer reliable prompts and structured outputs", "Build real Gemini-powered mobile and web assistants")
            ),
            SeedCourse(
                "crs_ml_dl", "cat_ai", "Artificial Intelligence",
                "Machine Learning & Deep Learning Fundamentals", "ML-DL",
                "Practical mathematical and coding track into supervised/unsupervised Machine Learning, Neural Networks, Deep Learning architectures, and model evaluation.",
                "14 Weeks", CourseLevel.ADVANCED, 4999, false, true,
                listOf("Data Preprocessing & Feature Engineering", "Regression, Classification & Ensemble Models", "Neural Networks & Backpropagation", "CNNs, Transformers & Model Deployment"),
                listOf("Train, evaluate, and tune ML & DL models", "Deploy inference pipelines confidently")
            ),

            // Category 5: DevOps & Cloud
            SeedCourse(
                "crs_devops_k8s", "cat_devops", "DevOps & Cloud",
                "DevOps Engineering: Linux, Docker, Kubernetes & CI/CD", "DEVOPS",
                "Production DevOps bootcamp covering Linux Administration, Git & GitHub, Docker containers, Kubernetes, OpenShift, Jenkins CI/CD, Ansible, and Terraform.",
                "16 Weeks", CourseLevel.INTERMEDIATE, 5499, true, true,
                listOf("Linux Shell, Permissions & Systemd", "Git & GitHub Branching Workflows", "Dockerfiles, Compose & Container Registries", "Kubernetes & OpenShift Cluster Orchestration", "Jenkins CI/CD, Ansible & Terraform IaC"),
                listOf("Containerize and orchestrate microservices on Kubernetes", "Automate zero-downtime CI/CD pipelines with Terraform")
            ),
            SeedCourse(
                "crs_multicloud", "cat_devops", "DevOps & Cloud",
                "Multi-Cloud Architect (AWS, Azure & Google Cloud)", "CLOUD-3",
                "Design scalable, cost-effective cloud infrastructure across AWS, Microsoft Azure, and Google Cloud (GCP) covering IAM, VPC networking, compute, and serverless.",
                "12 Weeks", CourseLevel.INTERMEDIATE, 4499, false, true,
                listOf("Cloud Compute, Storage & IAM Foundations", "VPC Networking & Load Balancing", "AWS, Azure & GCP Service Mapping", "Cloud Monitoring, FinOps & DevOps Projects"),
                listOf("Deploy resilient workloads across AWS, Azure, and GCP", "Apply cloud security and cost optimization practices")
            ),

            // Category 6: Hardware & Networking
            SeedCourse(
                "crs_ccna", "cat_hardware", "Hardware & Networking",
                "CCNA Networking, Routing, Switching & Security", "CCNA",
                "Master Networking Fundamentals, TCP/IP subnetting, VLANs, OSPF Routing & Switching, DNS & DHCP, Wireless Networking, Firewall Fundamentals, and Network Security.",
                "14 Weeks", CourseLevel.INTERMEDIATE, 3999, true, true,
                listOf("OSI Model, TCP/IP & IPv4/IPv6 Subnetting", "Switch Configuration, VLANs & STP", "Static & Dynamic Routing (OSPF)", "DNS, DHCP, NAT & Wireless Networks", "Firewall Rules & Enterprise Network Security"),
                listOf("Design, configure, and troubleshoot enterprise LAN/WAN networks", "Prepare for CCNA certification exams")
            ),
            SeedCourse(
                "crs_hardware", "cat_hardware", "Hardware & Networking",
                "Computer Hardware, Assembly & Laptop Repair", "HW-LAB",
                "Hands-on technician course covering motherboard diagnostics, PC assembly, BIOS/UEFI configuration, hardware troubleshooting, and laptop repair fundamentals.",
                "8 Weeks", CourseLevel.BEGINNER, 1999, false, false,
                listOf("PC Architecture, SMPS & Motherboard Layout", "Complete Desktop Assembly & BIOS Setup", "Hardware Diagnostics & Component Troubleshooting", "Laptop Disassembly, Thermal & Power Repair"),
                listOf("Assemble and diagnose desktop and laptop hardware", "Launch a career in IT hardware support")
            ),

            // Category 7: Server Administration
            SeedCourse(
                "crs_linux_win_srv", "cat_server", "Server Administration",
                "Linux & Windows Server Administration (AD, Nginx, VMware)", "SRV-PRO",
                "Enterprise sysadmin mastery: Linux Server Admin, Windows Server, Active Directory, DNS/DHCP Servers, Apache & Nginx Web Servers, VMware/Hyper-V Virtualization, Monitoring & Backup.",
                "16 Weeks", CourseLevel.ADVANCED, 4999, false, true,
                listOf("Linux Server Hardening, SSH & Storage (LVM)", "Windows Server & Active Directory GPOs", "DNS Server, DHCP Server & Apache/Nginx Hosting", "Database Server Tuning & Virtualization (VMware/Hyper-V)", "Server Monitoring, Automated Backup & Disaster Recovery"),
                listOf("Administer hybrid Linux and Windows enterprise servers", "Implement high-availability virtualization and backup plans")
            ),

            // Category 8: Advanced Technologies
            SeedCourse(
                "crs_cybersec", "cat_advanced", "Advanced Technologies",
                "Cybersecurity & Ethical Hacking Fundamentals", "CYBER",
                "Defensive and offensive security foundations covering threat modeling, vulnerability scanning, web app security (OWASP), SOC monitoring, and ethical hacking ethics.",
                "12 Weeks", CourseLevel.INTERMEDIATE, 3999, true, true,
                listOf("Cybersecurity Principles & Threat Landscape", "Network Reconnaissance & Vulnerability Assessment", "Web Application Security (OWASP Top 10)", "Incident Response, SIEM & Defensive Hardening"),
                listOf("Identify and remediate common network and web vulnerabilities", "Follow ethical security assessment standards")
            ),
            SeedCourse(
                "crs_analytics_bi", "cat_advanced", "Advanced Technologies",
                "Data Analytics, Power BI & Python Automation", "DA-BI",
                "Transform raw business data into executive insights using SQL, Python Pandas, interactive Power BI dashboards, IoT telemetry basics, and Software Testing workflows.",
                "12 Weeks", CourseLevel.BEGINNER, 3299, false, false,
                listOf("Data Cleaning & Exploratory Analysis", "Power BI Data Modeling & DAX Measures", "Python Automation for Reporting Pipelines", "QA Software Testing & IT Support Integration"),
                listOf("Build executive Power BI dashboards", "Automate recurring business analytics reports")
            )
        )

        // Batch 2: Courses
        val crsBatch = db.batch()
        courses.forEach { c ->
            crsBatch.set(
                db.collection("courses").document(c.id),
                mapOf(
                    "categoryId" to c.categoryId,
                    "categoryName" to c.categoryName,
                    "title" to c.title,
                    "shortCode" to c.shortCode,
                    "description" to c.description,
                    "duration" to c.duration,
                    "level" to c.level.name,
                    "language" to "English & Hindi",
                    "feeInr" to c.feeInr,
                    "instructorId" to adminUid,
                    "instructorName" to instructor,
                    "thumbnailKey" to c.categoryId,
                    "syllabus" to c.syllabus,
                    "outcomes" to c.outcomes,
                    "featured" to c.featured,
                    "popular" to c.popular,
                    "enrolledCount" to (40 + (c.title.length * 3)),
                    "status" to "PUBLISHED",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
        }
        crsBatch.commit().await()

        // Batch 3: Starter Video Lectures, Study Materials, Assignments, MCQ Exam Bank, Announcements & Institute Settings
        val sampleVideo1 = "https://storage.googleapis.com/gtv-videos-bucket/sample/ForBiggerBlazes.mp4"
        val sampleVideo2 = "https://storage.googleapis.com/gtv-videos-bucket/sample/ForBiggerEscapes.mp4"
        val contentBatch = db.batch()

        val lessonSeeds = listOf(
            Triple("crs_python", "Python Programming & Automation", listOf(
                Triple("les_py_1", "1. Python Setup, Variables & Data Types", "Install Python 3, configure VS Code, and explore strings, integers, lists, tuples, and dictionaries with interactive REPL examples."),
                Triple("les_py_2", "2. Control Flow, Loops & Functions", "Master if/elif/else conditionals, for/while loops, list comprehensions, and modular functions with type hints."),
                Triple("les_py_3", "3. Object-Oriented Python & API Requests", "Design reusable classes, handle exceptions cleanly, and fetch live JSON APIs for real-world automation scripts.")
            )),
            Triple("crs_devops_k8s", "DevOps Engineering: Linux, Docker, Kubernetes & CI/CD", listOf(
                Triple("les_dev_1", "1. Linux File Permissions, Systemd & Shell Scripting", "Navigate the Linux filesystem, manage chmod/chown permissions, inspect services with systemctl, and write Bash automation scripts."),
                Triple("les_dev_2", "2. Docker Containers & Multi-Stage Builds", "Write lean Dockerfiles, manage container networks and volumes, and orchestrate local stacks using Docker Compose."),
                Triple("les_dev_3", "3. Kubernetes Pods, Deployments & Services", "Deploy resilient containerized workloads on Kubernetes clusters with rolling updates, ConfigMaps, and health probes.")
            )),
            Triple("crs_genai", "Generative AI, Google Gemini & Prompt Engineering", listOf(
                Triple("les_ai_1", "1. How LLMs Work & Structured Prompting", "Understand tokenization, context windows, system instructions, few-shot prompting, and reducing hallucinations."),
                Triple("les_ai_2", "2. Building Applications with Google Gemini", "Generate streaming responses, structured JSON schemas, and multimodal vision analysis using Gemini models.")
            )),
            Triple("crs_adca", "ADCA – Advanced Diploma in Computer Application", listOf(
                Triple("les_adca_1", "1. Computer Architecture, OS & File Management", "Understand CPU, RAM, SSD storage, Windows settings, shortcuts, and organized digital folder hierarchies."),
                Triple("les_adca_2", "2. Microsoft Excel Formulas & PivotTables", "Master SUMIFS, VLOOKUP/XLOOKUP, conditional formatting, and executive PivotTable dashboards.")
            )),
            Triple("crs_ccna", "CCNA Networking, Routing, Switching & Security", listOf(
                Triple("les_ccna_1", "1. TCP/IP Model & IPv4 Subnetting Mastery", "Calculate subnet masks, CIDR blocks, network/broadcast addresses, and host ranges rapidly for CCNA exams."),
                Triple("les_ccna_2", "2. VLANs, Trunking & Firewall Fundamentals", "Segment broadcast domains using 802.1Q VLANs and enforce least-privilege packet filtering rules.")
            ))
        )

        lessonSeeds.forEach { (courseId, courseTitle, lessons) ->
            lessons.forEachIndexed { idx, (lesId, lesTitle, lesSummary) ->
                contentBatch.set(
                    db.collection("lessons").document(lesId),
                    mapOf(
                        "courseId" to courseId,
                        "courseTitle" to courseTitle,
                        "title" to lesTitle,
                        "summary" to lesSummary,
                        "videoUrl" to if (idx % 2 == 0) sampleVideo1 else sampleVideo2,
                        "durationMinutes" to (16 + idx * 7),
                        "orderIndex" to (idx + 1),
                        "materialTitle" to "$lesTitle – Lecture Notes (PDF)",
                        "materialUrl" to "https://developer.android.com/docs",
                        "downloadable" to true,
                        "instructorId" to adminUid,
                        "status" to "PUBLISHED",
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
        }

        // Study Materials
        val materials = listOf(
            mapOf(
                "docId" to "mat_linux_cheat",
                "courseId" to "crs_devops_k8s",
                "courseTitle" to "DevOps Engineering: Linux, Docker, Kubernetes & CI/CD",
                "title" to "Essential Linux & Docker Command Cheat Sheet",
                "materialType" to "CHEATSHEET",
                "description" to "Quick-reference production commands for Linux sysadmins, Docker builds, and kubectl debugging.",
                "fileUrl" to "https://docs.docker.com/get-started/",
                "contentPreview" to "# LINUX ADMINISTRATION\nls -lah                  # List files with permissions\nchmod 750 deploy.sh      # Set owner rwx, group rx\nsystemctl status nginx   # Inspect service health\nss -tulpn                # Show open TCP/UDP ports\n\n# DOCKER & KUBERNETES\ndocker build -t aiet-app:1.0 .\ndocker compose up -d\nkubectl get pods -A\nkubectl logs -f deploy/api-server"
            ),
            mapOf(
                "docId" to "mat_python_notes",
                "courseId" to "crs_python",
                "courseTitle" to "Python Programming & Automation",
                "title" to "Python 3 Core Syntax & OOP Study Notes",
                "materialType" to "PDF",
                "description" to "Structured revision booklet covering functions, dataclasses, file I/O, and exception handling.",
                "fileUrl" to "https://docs.python.org/3/tutorial/",
                "contentPreview" to "from dataclasses import dataclass\n\n@dataclass\nclass Student:\n    name: str\n    course: str\n    score: int\n\n    def passed(self) -> bool:\n        return self.score >= 60\n\n# List comprehension example\ntop_scores = [s.name for s in students if s.passed()]"
            ),
            mapOf(
                "docId" to "mat_ccna_subnet",
                "courseId" to "crs_ccna",
                "courseTitle" to "CCNA Networking, Routing, Switching & Security",
                "title" to "IPv4 CIDR & Subnetting Lab Workbook",
                "materialType" to "PRACTICAL",
                "description" to "Step-by-step subnetting tables, wildcard masks, and router CLI verification commands.",
                "fileUrl" to "https://www.cisco.com/site/us/en/learn/training-certifications/certifications/enterprise/ccna/index.html",
                "contentPreview" to "CIDR QUICK TABLE:\n/24 -> 255.255.255.0   (254 usable hosts)\n/25 -> 255.255.255.128 (126 usable hosts)\n/26 -> 255.255.255.192 (62 usable hosts)\n/27 -> 255.255.255.224 (30 usable hosts)\n/30 -> 255.255.255.252 (2 usable hosts - P2P links)"
            ),
            mapOf(
                "docId" to "mat_excel_formulas",
                "courseId" to "crs_adca",
                "courseTitle" to "ADCA – Advanced Diploma in Computer Application",
                "title" to "MS Excel Top 25 Office Formulas Guide",
                "materialType" to "NOTES",
                "description" to "Practical formulas used daily in corporate accounting, HR, and inventory sheets.",
                "fileUrl" to "https://support.microsoft.com/excel",
                "contentPreview" to "=XLOOKUP(A2, D2:D50, E2:E50, \"Not Found\")\n=SUMIFS(C2:C100, A2:A100, \"Delhi\", B2:B100, \">=5000\")\n=IF(B2>=60, \"PASS\", \"FAIL\")\n=COUNTIF(StatusRange, \"Completed\")"
            )
        )

        materials.forEach { m ->
            val id = m["docId"] as String
            contentBatch.set(
                db.collection("materials").document(id),
                mapOf(
                    "courseId" to m["courseId"],
                    "courseTitle" to m["courseTitle"],
                    "title" to m["title"],
                    "materialType" to m["materialType"],
                    "description" to m["description"],
                    "fileUrl" to m["fileUrl"],
                    "contentPreview" to m["contentPreview"],
                    "downloadable" to true,
                    "instructorId" to adminUid,
                    "status" to "PUBLISHED",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
        }

        // Assignments
        val assignments = listOf(
            arrayOf("asgn_py_cli", "crs_python", "Python Programming & Automation", "Build a Student Grade Calculator Script", "Write a Python script that accepts 5 subject marks, computes total & percentage, assigns a grade (A+/A/B/C/Fail), and prints a formatted report. Paste your code or attach your .py file.", "20 Dec 2026", "100"),
            arrayOf("asgn_docker_nginx", "crs_devops_k8s", "DevOps Engineering: Linux, Docker, Kubernetes & CI/CD", "Containerize a Static Site with Nginx Dockerfile", "Create a Dockerfile based on nginx:alpine that copies an index.html page and exposes port 80. Include the exact docker build and docker run commands you tested.", "24 Dec 2026", "100"),
            arrayOf("asgn_ccna_vlsm", "crs_ccna", "CCNA Networking, Routing, Switching & Security", "VLSM Subnet Design for AIET Campus", "Divide 192.168.10.0/24 into 3 subnets for Lab A (60 hosts), Lab B (28 hosts), and Admin Office (12 hosts). Provide network ID, mask, and usable host ranges.", "28 Dec 2026", "100")
        )
        assignments.forEach { a ->
            contentBatch.set(
                db.collection("assignments").document(a[0]),
                mapOf(
                    "courseId" to a[1],
                    "courseTitle" to a[2],
                    "title" to a[3],
                    "instructions" to a[4],
                    "dueDateLabel" to a[5],
                    "maxMarks" to a[6].toInt(),
                    "instructorId" to adminUid,
                    "status" to "PUBLISHED",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
        }

        // MCQ Exam Bank
        data class QSeed(val id: String, val courseId: String, val q: String, val opts: List<String>, val ans: Int, val exp: String)
        val questions = listOf(
            QSeed("q_py_1", "crs_python", "Which Python data structure stores unique, unordered elements and supports mathematical union/intersection?", listOf("list", "tuple", "set", "deque"), 2, "A Python set stores unique hashable elements and supports O(1) membership checks plus union (|) and intersection (&)."),
            QSeed("q_py_2", "crs_python", "What is the output of len({\"a\": 1, \"b\": 2, \"a\": 3}) in Python?", listOf("3", "2", "1", "KeyError"), 1, "Dictionary keys are unique; the second \"a\": 3 overwrites \"a\": 1, leaving 2 keys: \"a\" and \"b\"."),
            QSeed("q_py_3", "crs_python", "Which keyword defines a generator function that yields values lazily in Python?", listOf("return", "yield", "async", "emit"), 1, "The yield keyword suspends function execution and produces values lazily one item at a time."),
            QSeed("q_py_4", "crs_python", "Which statement safely opens a file and guarantees it closes even if an error occurs?", listOf("open('a.txt')", "try open('a.txt')", "with open('a.txt') as f:", "file.auto('a.txt')"), 2, "The with context manager automatically invokes __exit__ to close the file handle safely."),

            QSeed("q_dev_1", "crs_devops_k8s", "Which Linux command displays all currently listening TCP and UDP network sockets with process IDs?", listOf("ls -la", "ss -tulpn", "chmod +x", "df -h"), 1, "ss -tulpn lists TCP (-t), UDP (-u), listening (-l), process info (-p), and numeric ports (-n)."),
            QSeed("q_dev_2", "crs_devops_k8s", "In Kubernetes, what is the smallest deployable computing unit that can contain one or more containers?", listOf("Node", "Ingress", "Pod", "Namespace"), 2, "A Pod is the smallest deployable object in Kubernetes and shares network IP and storage volumes across its containers."),
            QSeed("q_dev_3", "crs_devops_k8s", "Which Dockerfile instruction defines the base image layer?", listOf("RUN", "FROM", "COPY", "CMD"), 1, "FROM initializes a new build stage and sets the base image for subsequent instructions."),

            QSeed("q_ccna_1", "crs_ccna", "How many usable host IPv4 addresses are available in a /26 subnet?", listOf("30", "62", "64", "126"), 1, "A /26 subnet leaves 6 host bits: 2^6 - 2 = 62 usable host addresses (subtracting network and broadcast IDs)."),
            QSeed("q_ccna_2", "crs_ccna", "Which protocol automatically assigns IP addresses, subnet masks, and default gateways to network clients?", listOf("DNS", "DHCP", "ARP", "SNMP"), 1, "DHCP (Dynamic Host Configuration Protocol) leases IP configuration dynamically to network clients."),
            QSeed("q_ccna_3", "crs_ccna", "At which OSI layer do Ethernet switches forward frames using MAC addresses?", listOf("Layer 1 (Physical)", "Layer 2 (Data Link)", "Layer 3 (Network)", "Layer 4 (Transport)"), 1, "Switches operate at Layer 2 (Data Link) and make forwarding decisions based on MAC address tables."),

            QSeed("q_ai_1", "crs_genai", "What technique provides 2–5 labeled input/output examples inside a prompt to guide an LLM's output format?", listOf("Zero-shot prompting", "Few-shot prompting", "Quantization", "Gradient clipping"), 1, "Few-shot prompting demonstrates the exact expected pattern and reasoning style via concrete examples."),
            QSeed("q_ai_2", "crs_genai", "Why is configuring a JSON responseSchema useful when calling Gemini in production apps?", listOf("It compresses video files", "It guarantees valid structured JSON matching your data model", "It disables App Check", "It removes network latency"), 1, "Enforcing a responseSchema ensures clean, parseable JSON without markdown code fences or unexpected keys.")
        )
        questions.forEach { q ->
            contentBatch.set(
                db.collection("exam_questions").document(q.id),
                mapOf(
                    "courseId" to q.courseId,
                    "questionText" to q.q,
                    "options" to q.opts,
                    "correctIndex" to q.ans,
                    "explanation" to q.exp,
                    "marks" to 1,
                    "instructorId" to adminUid,
                    "status" to "PUBLISHED",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
        }

        // Announcements & Default Institute Settings
        contentBatch.set(
            db.collection("announcements").document("ann_welcome_2026"),
            mapOf(
                "title" to "Welcome to AIET Digital Campus 2026!",
                "body" to "Explore all 8 technology tracks — from ADCA and Python to Kubernetes, CCNA, and Generative AI. Complete lessons, pass online exams, and claim your verified AIET certificate.",
                "category" to "ANNOUNCEMENT",
                "authorId" to adminUid,
                "authorName" to instructor,
                "status" to "PUBLISHED",
                "createdAt" to FieldValue.serverTimestamp()
            )
        )
        contentBatch.set(
            db.collection("announcements").document("ann_exam_schedule"),
            mapOf(
                "title" to "Monthly Certification Examinations Open",
                "body" to "Online MCQ certification exams for Python, DevOps, CCNA, and Generative AI are live. Score 60% or above to unlock your verifiable AIET digital certificate immediately.",
                "category" to "EXAM",
                "authorId" to adminUid,
                "authorName" to instructor,
                "status" to "PUBLISHED",
                "createdAt" to FieldValue.serverTimestamp()
            )
        )
        contentBatch.set(
            db.collection("app_settings").document("default"),
            mapOf(
                "instituteName" to "AIET – Advanced Institute of Education & Technology",
                "tagline" to "Learn. Practice. Build. Succeed.",
                "supportEmail" to "support@aiet-institute.edu",
                "supportPhone" to "+91 98765 43210",
                "certificatePrefix" to "AIET-2026",
                "allowNewEnrollments" to true,
                "status" to "ACTIVE",
                "updatedBy" to adminUid,
                "updatedAt" to FieldValue.serverTimestamp()
            )
        )
        contentBatch.commit().await()

        return categories.size + courses.size + materials.size + assignments.size + questions.size
    }
}
