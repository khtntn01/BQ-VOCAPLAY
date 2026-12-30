// Dữ liệu ngữ pháp chuẩn (chuyển thể 100% từ defaultGrammarTopics trong MainActivity.kt)
window.BQ_DEFAULT_GRAMMAR_TOPICS = [
  {
    id: "present_simple",
    title: "Thì Hiện Tại Đơn (Present Simple)",
    description: "Thì cơ bản nhất dùng để diễn tả sự thật hiển nhiên, thói quen hoặc hành động lặp đi lặp lại.",
    level: "Beginner",
    formula: "Động từ thường:\n(+) S + V(s/es)\n(-) S + do/does + not + V_inf\n(?) Do/Does + S + V_inf?\n\nĐộng từ tobe:\n(+) S + am/is/are + N/Adj\n(-) S + am/is/are + not + N/Adj\n(?) Am/Is/Are + S + N/Adj?",
    usage: "• Diễn tả một chân lý, sự thật hiển nhiên (The sun rises in the east).\n• Diễn tả một thói quen hoặc hành động xảy ra thường xuyên ở hiện tại (I go to school every day).\n• Diễn tả lịch trình, thời khóa biểu đã có sẵn (The train leaves at 8 AM).\n• Diễn tả suy nghĩ, cảm xúc, trạng thái ở hiện tại (She loves music).",
    signals: "• Trạng từ chỉ tần suất (Adverbs of frequency): always (luôn luôn), usually (thường xuyên), often (thường), frequently, sometimes (thỉnh thoảng), occasionally, seldom (hiếm khi), rarely (hiếm khi), hardly ever, never (không bao giờ).\n  👉 Vị trí: Đứng trước động từ thường, đứng sau động từ to be và trợ động từ.\n• Cụm từ chỉ sự lặp lại với \"every\": every day (mỗi ngày), every week (mỗi tuần), every month (mỗi tháng), every year (mỗi năm), every morning/afternoon/evening...\n• Cụm từ chỉ số lần: once a day/week (1 lần/ngày, tuần), twice a week/month (2 lần/tuần, tháng), three times a year (3 lần/năm)...\n• As a rule (theo thông lệ), on Mondays/Sundays (vào các ngày thứ Hai/Chủ Nhật).",
    detailedSections: [],
    examples: [
      ["The earth rotates around the sun.", "Trái đất tự quay quanh mặt trời (Sự thật hiển nhiên)."],
      ["He usually drinks coffee every morning.", "Anh ấy thường uống cà phê vào mỗi buổi sáng (Dấu hiệu: usually, every morning)."],
      ["Water boils at 100 degrees Celsius.", "Nước sôi ở 100 độ C."],
      ["She goes to the gym three times a week.", "Cô ấy đi tập gym 3 lần một tuần (Dấu hiệu: three times a week)."]
    ],
    quiz: [
      {
        question: "She usually _______ (work) at a hospital.",
        options: ["work", "works", "working", "worked"],
        correctAnswerIndex: 1,
        explanation: "Dấu hiệu 'usually' chỉ thì hiện tại đơn. Chủ ngữ là ngôi thứ ba số ít 'She' nên động từ 'work' phải thêm 's' thành 'works'."
      },
      {
        question: "Water _______ at 100 degrees Celsius.",
        options: ["boil", "boils", "boiling", "is boiling"],
        correctAnswerIndex: 1,
        explanation: "Nước sôi ở 100 độ C là một sự thật hiển nhiên/quy luật tự nhiên, dùng thì hiện tại đơn với chủ ngữ số ít 'Water' (danh từ không đếm được)."
      },
      {
        question: "They _______ (not study) on Sundays.",
        options: ["don't study", "doesn't study", "not study", "aren't study"],
        correctAnswerIndex: 0,
        explanation: "Dấu hiệu 'on Sundays' (vào các ngày Chủ Nhật - lặp lại). Với chủ ngữ số nhiều 'They' trong câu phủ định thì hiện tại đơn, ta dùng 'don't + V_inf'."
      }
    ]
  },
  {
    id: "present_continuous",
    title: "Thì Hiện Tại Tiếp Diễn (Present Continuous)",
    description: "Diễn tả hành động đang diễn ra ngay tại thời điểm nói hoặc xung quanh thời điểm nói.",
    level: "Beginner",
    formula: "(+) S + am/is/are + V-ing\n(-) S + am/is/are + not + V-ing\n(?) Am/Is/Are + S + V-ing?",
    usage: "• Diễn tả hành động đang xảy ra ngay lúc nói (She is studying English right now).\n• Diễn tả hành động đang diễn ra xung quanh thời điểm nói nhưng không nhất thiết ngay lúc nói (I am reading a great book these days).\n• Diễn tả kế hoạch chắc chắn sẽ xảy ra trong tương lai gần, thường đã có lịch hẹn (We are flying to Tokyo tomorrow).\n• Phàn nàn về thói quen xấu lặp đi lặp lại (đi với 'always', 'constantly': He is always losing his keys!).",
    signals: "• Trạng từ chỉ thời gian hiện tại: now (bây giờ), right now (ngay bây giờ), at the moment (ngay lúc này), at present (hiện tại), currently (hiện đang), today, this week/month, these days.\n• Các câu mệnh lệnh/cảm thán thu hút sự chú ý ở đầu câu:\n  - Look! (Nhìn kìa!) / Watch out! (Coi chừng!)\n  - Listen! (Nghe kìa!)\n  - Keep silent! / Be quiet! (Hãy giữ im lặng!)\n  - Watch! / Hurry up! (Nhanh lên!)",
    detailedSections: [],
    examples: [
      ["Listen! Someone is knocking at the door.", "Nghe kìa! Có ai đó đang gõ cửa (Dấu hiệu: Listen!)."],
      ["They are building a new hospital at present.", "Hiện tại họ đang xây dựng một bệnh viện mới (Dấu hiệu: at present)."],
      ["He is always forgetting his homework!", "Cậu ấy lúc nào cũng quên bài tập về nhà! (Phàn nàn với always)."]
    ],
    quiz: [
      {
        question: "Be quiet! The baby _______ (sleep) in the bedroom.",
        options: ["sleeps", "slept", "is sleeping", "has slept"],
        correctAnswerIndex: 2,
        explanation: "Dấu hiệu 'Be quiet!' (Hãy giữ trật tự!) báo hiệu hành động đang diễn ra ngay lúc nói, chia thì Hiện tại tiếp diễn: 'is sleeping'."
      },
      {
        question: "Look! The bus _______ (come).",
        options: ["comes", "is coming", "came", "will come"],
        correctAnswerIndex: 1,
        explanation: "Dấu hiệu 'Look!' ở đầu câu cho biết sự việc đang diễn ra trước mắt, dùng Hiện tại tiếp diễn 'is coming'."
      }
    ]
  },
  {
    id: "present_perfect",
    title: "Thì Hiện Tại Hoàn Thành (Present Perfect)",
    description: "Diễn tả hành động đã xảy ra trong quá khứ nhưng kéo dài đến hiện tại hoặc để lại kết quả ở hiện tại.",
    level: "Intermediate",
    formula: "(+) S + have/has + V-ed / V3\n(-) S + have/has + not + V-ed / V3\n(?) Have/Has + S + V-ed / V3?",
    usage: "• Diễn tả hành động bắt đầu trong quá khứ, kéo dài đến hiện tại và có thể tiếp diễn trong tương lai (I have lived here for 5 years).\n• Diễn tả trải nghiệm, kinh nghiệm tính đến thời điểm hiện tại (I have never been to Japan).\n• Diễn tả hành động vừa mới xảy ra hoặc đã hoàn tất nhưng kết quả còn lưu lại ở hiện tại (We have just finished dinner).\n• Diễn tả hành động đã thực hiện nhiều lần từ quá khứ đến nay (She has watched this movie three times).",
    signals: "• just (vừa mới), recently / lately (gần đây).\n• already (đã... rồi - thường đứng giữa have/has và V3 hoặc cuối câu).\n• yet (chưa - dùng trong câu phủ định và nghi vấn, đặt ở cuối câu).\n• ever (đã từng), never (chưa bao giờ - dùng nói về trải nghiệm).\n• since + mốc thời gian (since 2018, since last week, since I was a child...).\n• for + khoảng thời gian (for 5 years, for a long time, for two months...).\n• so far / until now / up to now / up to the present (cho đến nay).\n• in/over the past/last + số năm (in the last 3 years).\n• This is the first/second/... time + S + have/has + V3/ed (Đây là lần đầu tiên/thứ hai...).\n• So sánh nhất + S + have/has + ever + V3/ed.",
    detailedSections: [],
    examples: [
      ["They have just built a new school near my house.", "Họ vừa mới xây một ngôi trường mới gần nhà tôi (Dấu hiệu: just)."],
      ["She has worked for this company since 2018.", "Cô ấy đã làm việc cho công ty này kể từ năm 2018 (Dấu hiệu: since + mốc thời gian)."],
      ["Have you finished your report yet?", "Bạn đã hoàn thành báo cáo của mình chưa? (Dấu hiệu: yet ở cuối câu nghi vấn)."]
    ],
    quiz: [
      {
        question: "He _______ (write) three books so far.",
        options: ["write", "wrote", "has written", "is writing"],
        correctAnswerIndex: 2,
        explanation: "Dấu hiệu 'so far' (cho đến nay) chỉ hành động kéo dài từ quá khứ đến hiện tại, chia thì hiện tại hoàn thành: 'has written'."
      },
      {
        question: "I have lived here _______ 2015.",
        options: ["for", "since", "in", "ago"],
        correctAnswerIndex: 1,
        explanation: "Ta dùng 'since' trước một mốc thời gian bắt đầu hành động (2015), còn 'for' dùng trước một khoảng thời gian."
      }
    ]
  },
  {
    id: "past_simple",
    title: "Thì Quá Khứ Đơn (Past Simple)",
    description: "Dùng để diễn tả một hành động đã xảy ra và chấm dứt hoàn toàn trong quá khứ.",
    level: "Beginner",
    formula: "Động từ thường:\n(+) S + V-ed / V2\n(-) S + did + not + V_inf\n(?) Did + S + V_inf?\n\nĐộng từ tobe:\n(+) S + was/were + N/Adj\n(-) S + was/were + not + N/Adj\n(?) Was/Were + S + N/Adj?",
    usage: "• Diễn tả hành động đã xảy ra và kết thúc hoàn toàn trong quá khứ tại một thời điểm xác định (They bought a car yesterday).\n• Diễn tả một chuỗi hành động xảy ra liên tiếp trong quá khứ (She entered the room, turned on the light, and sat down).\n• Diễn tả thói quen trong quá khứ nay không còn nữa (tương đương cấu trúc 'used to + V_inf').",
    signals: "• yesterday (hôm qua), yesterday morning/afternoon/evening.\n• last + thời gian: last night (tối qua), last week (tuần trước), last month (tháng trước), last year (năm ngoái), last summer...\n• khoảng thời gian + ago: two days ago (2 ngày trước), three years ago (3 năm trước), a long time ago (cách đây đã lâu)...\n• in + năm/thế kỷ trong quá khứ: in 1995, in 2020, in the 19th century...\n• in the past (trong quá khứ), the other day (hôm nọ), once upon a time (ngày xửa ngày xưa).\n• when + mệnh đề chia thì quá khứ đơn (When I was a child / When I lived in Hanoi...).",
    detailedSections: [],
    examples: [
      ["I met my best friend ten years ago.", "Tôi đã gặp người bạn thân nhất của mình 10 năm trước (Dấu hiệu: ten years ago)."],
      ["We watched an amazing movie last night.", "Chúng tôi đã xem một bộ phim tuyệt vời tối qua (Dấu hiệu: last night)."],
      ["He did not (didn't) call me yesterday.", "Anh ấy đã không gọi cho tôi ngày hôm qua (Dấu hiệu: yesterday)."]
    ],
    quiz: [
      {
        question: "We _______ (go) to Paris last summer.",
        options: ["go", "goes", "went", "gone"],
        correctAnswerIndex: 2,
        explanation: "'last summer' chỉ mốc thời gian trong quá khứ, ta dùng quá khứ đơn. Động từ bất quy tắc của 'go' ở cột 2 là 'went'."
      },
      {
        question: "Where _______ you go yesterday?",
        options: ["do", "did", "was", "were"],
        correctAnswerIndex: 1,
        explanation: "Trong câu hỏi thì quá khứ đơn (dấu hiệu 'yesterday') với động từ thường, ta dùng trợ động từ 'did' đặt trước chủ ngữ."
      }
    ]
  },
  {
    id: "past_continuous",
    title: "Thì Quá Khứ Tiếp Diễn (Past Continuous)",
    description: "Diễn tả hành động đang diễn ra tại một thời điểm cụ thể trong quá khứ hoặc đang diễn ra thì có hành động khác xen vào.",
    level: "Intermediate",
    formula: "(+) S + was/were + V-ing\n(-) S + was/were + not + V-ing\n(?) Was/Were + S + V-ing?",
    usage: "• Diễn tả hành động đang diễn ra tại một thời điểm xác định trong quá khứ (I was having dinner at 7 PM yesterday).\n• Diễn tả một hành động đang diễn ra (chia QKTD) thì một hành động khác bất ngờ cắt ngang (chia QKĐ) (When I was walking home, it started to rain).\n• Diễn tả hai hay nhiều hành động diễn ra song song cùng lúc trong quá khứ (While my mom was cooking, my dad was reading a newspaper).",
    signals: "• at + giờ cụ thể + thời gian trong quá khứ: at 8 o'clock last night, at 5 PM yesterday...\n• at this/that time + thời gian trong quá khứ: at this time yesterday (vào giờ này hôm qua), at that time (vào lúc đó), at this time last week...\n• Liên từ \"when\" (khi) và \"while\" (trong khi):\n  - While + S + was/were + V-ing, S + V2/ed (hoặc was/were + V-ing).\n  - S + was/were + V-ing + when + S + V2/ed.",
    detailedSections: [],
    examples: [
      ["At 9 PM last night, I was doing my homework.", "Vào lúc 9 giờ tối qua, tôi đang làm bài tập về nhà (Dấu hiệu: At 9 PM last night)."],
      ["While we were playing football, it suddenly rained.", "Trong khi chúng tôi đang đá bóng thì trời đột nhiên mưa (Dấu hiệu: While)."],
      ["She was cooking while her husband was cleaning the house.", "Cô ấy đang nấu ăn trong khi chồng cô ấy đang dọn nhà (Hai hành động song song)."]
    ],
    quiz: [
      {
        question: "They _______ (watch) TV at 8 PM yesterday.",
        options: ["watched", "were watching", "are watching", "have watched"],
        correctAnswerIndex: 1,
        explanation: "Dấu hiệu 'at 8 PM yesterday' (giờ cụ thể trong quá khứ) dùng thì Quá khứ tiếp diễn: 'were watching'."
      },
      {
        question: "When the phone rang, she _______ (take) a shower.",
        options: ["took", "was taking", "is taking", "takes"],
        correctAnswerIndex: 1,
        explanation: "Hành động đang tắm diễn ra (was taking - QKTD) thì tiếng chuông điện thoại reo xen vào (rang - QKĐ)."
      }
    ]
  },
  {
    id: "past_perfect",
    title: "Thì Quá Khứ Hoàn Thành (Past Perfect)",
    description: "Diễn tả một hành động đã xảy ra và hoàn tất trước một thời điểm hoặc một hành động khác trong quá khứ.",
    level: "Intermediate",
    formula: "(+) S + had + V-ed / V3\n(-) S + had + not (hadn't) + V-ed / V3\n(?) Had + S + V-ed / V3?",
    usage: "• Diễn tả hành động đã hoàn thành trước một hành động khác trong quá khứ (Hành động xảy ra trước dùng QKHT had + V3/ed, hành động xảy ra sau dùng QKĐ V2/ed).\n• Diễn tả hành động đã hoàn thành trước một mốc thời gian xác định trong quá khứ (by 2010, before 9 PM last night).\n• Dùng trong câu điều kiện loại 3 (If + S + had + V3/ed, S + would have + V3/ed).",
    signals: "• before (trước khi): S + had + V3/ed + BEFORE + S + V2/ed.\n• after (sau khi): AFTER + S + had + V3/ed, S + V2/ed.\n• by the time (vào lúc): BY THE TIME + S + V2/ed, S + had + V3/ed.\n• by + mốc thời gian trong quá khứ (by 10 PM last night, by the end of last year).\n• prior to that time, until then, as soon as, when, no sooner... than..., hardly/scarcely... when...",
    detailedSections: [],
    examples: [
      ["The train had left before we arrived at the station.", "Chuyến tàu đã rời đi trước khi chúng tôi đến nhà ga (Dấu hiệu: before)."],
      ["After he had finished his work, he went home.", "Sau khi anh ấy làm xong việc, anh ấy mới về nhà (Dấu hiệu: After)."],
      ["By the time the police arrived, the thief had escaped.", "Vào lúc cảnh sát tới nơi thì tên trộm đã tẩu thoát rồi (Dấu hiệu: By the time)."]
    ],
    quiz: [
      {
        question: "By the time we got to the cinema, the movie _______ (start).",
        options: ["started", "has started", "had started", "was starting"],
        correctAnswerIndex: 2,
        explanation: "Cấu trúc 'By the time + S + V2/ed, S + had + V3/ed': Bộ phim đã bắt đầu trước khi chúng tôi đến rạp."
      },
      {
        question: "She went to bed after she _______ (finish) her homework.",
        options: ["had finished", "finished", "has finished", "finishes"],
        correctAnswerIndex: 0,
        explanation: "Sau 'after' chỉ hành động xảy ra trước trong quá khứ nên chia ở thì Quá khứ hoàn thành 'had finished'."
      }
    ]
  },
  {
    id: "future_simple",
    title: "Thì Tương Lai Đơn (Future Simple)",
    description: "Diễn tả quyết định ngay tại thời điểm nói, dự đoán không có căn cứ hoặc lời hứa, đề nghị trong tương lai.",
    level: "Beginner",
    formula: "(+) S + will + V_inf\n(-) S + will not (won't) + V_inf\n(?) Will + S + V_inf?",
    usage: "• Diễn tả một quyết định nảy sinh ngay tại thời điểm nói (I'm thirsty. I will buy some water).\n• Diễn tả một dự đoán mang tính chủ quan, không có căn cứ rõ ràng (I think it will rain tomorrow).\n• Đưa ra lời hứa, lời yêu cầu, lời đề nghị hoặc lời đe dọa (I promise I won't tell anyone).\n• Dùng trong mệnh đề chính của câu điều kiện loại 1 (If it is sunny, we will go camping).",
    signals: "• Trạng từ chỉ thời gian trong tương lai:\n  - tomorrow (ngày mai), tonight (tối nay).\n  - next + thời gian: next week (tuần tới), next month (tháng tới), next year (năm tới), next Sunday...\n  - in + khoảng thời gian: in 2 minutes (trong 2 phút nữa), in 3 days (trong 3 ngày nữa)...\n  - soon (sớm thôi), someday (một ngày nào đó), in the future (trong tương lai).\n• Động từ hoặc trạng từ chỉ quan điểm/phỏng đoán trong câu:\n  - Động từ: think (nghĩ), believe (tin), suppose (cho là), expect (kỳ vọng), hope (hy vọng), promise (hứa).\n  - Trạng từ: perhaps, maybe, probably (có lẽ), certainly (chắc chắn).",
    detailedSections: [],
    examples: [
      ["I think our team will win the match tomorrow.", "Tôi nghĩ đội của chúng ta sẽ thắng trận đấu ngày mai (Dấu hiệu: think, tomorrow)."],
      ["She will travel to Korea next month.", "Cô ấy sẽ đi du lịch Hàn Quốc vào tháng tới (Dấu hiệu: next month)."],
      ["Don't worry, I will help you with your luggage.", "Đừng lo, tôi sẽ giúp bạn mang hành lý (Quyết định ngay lúc nói)."]
    ],
    quiz: [
      {
        question: "I think humans _______ (live) on Mars in the future.",
        options: ["live", "lived", "will live", "have lived"],
        correctAnswerIndex: 2,
        explanation: "Dấu hiệu 'I think' và 'in the future' diễn tả dự đoán trong tương lai, chia thì Tương lai đơn 'will live'."
      },
      {
        question: "We _______ (visit) our grandparents next weekend.",
        options: ["will visit", "visited", "visits", "have visited"],
        correctAnswerIndex: 0,
        explanation: "Dấu hiệu 'next weekend' (cuối tuần tới) chỉ thời gian trong tương lai, dùng 'will visit'."
      }
    ]
  },
  {
    id: "near_future",
    title: "Thì Tương Lai Gần (Near Future - Be going to)",
    description: "Diễn tả kế hoạch, dự định đã được sắp xếp từ trước hoặc dự đoán có căn cứ, dẫn chứng cụ thể ở hiện tại.",
    level: "Beginner",
    formula: "(+) S + am/is/are + going to + V_inf\n(-) S + am/is/are + not + going to + V_inf\n(?) Am/Is/Are + S + going to + V_inf?",
    usage: "• Diễn tả một dự định, kế hoạch đã được quyết định trước thời điểm nói (We are going to buy a new house next year).\n• Diễn tả một dự đoán chắc chắn sẽ xảy ra trong tương lai gần dựa trên dấu hiệu, bằng chứng cụ thể ngay trước mắt (Look at those black clouds! It is going to rain).",
    signals: "• Các trạng từ thời gian tương lai giống Tương lai đơn: tomorrow, tonight, next week/month/year, soon...\n• Điểm khác biệt quan trọng để nhận biết:\n  - Trong câu có tình huống/dấu hiệu bằng chứng rõ ràng ở hiện tại (Ví dụ: \"Look at those dark clouds!\", \"Watch out!\", \"She is pregnant...\").\n  - Trong câu nhấn mạnh kế hoạch đã chuẩn bị sẵn (đã mua vé, đã lên lịch, đã tiết kiệm tiền...).",
    detailedSections: [],
    examples: [
      ["Look at those dark clouds! It is going to rain.", "Nhìn những đám mây đen kìa! Trời sắp mưa rồi (Dự đoán có căn cứ rõ ràng)."],
      ["I have saved enough money. I am going to buy a motorbike next week.", "Tôi đã tiết kiệm đủ tiền. Tôi dự định mua xe máy vào tuần tới (Kế hoạch từ trước)."]
    ],
    quiz: [
      {
        question: "Look at that car! It is driving too fast. It _______ (crash)!",
        options: ["crashes", "is going to crash", "crashed", "has crashed"],
        correctAnswerIndex: 1,
        explanation: "Có dấu hiệu bằng chứng trực tiếp trước mắt ('Look at that car! It is driving too fast'), nên dùng 'is going to crash'."
      },
      {
        question: "Why did you buy so much paint? — I _______ (paint) my room tomorrow.",
        options: ["will paint", "am going to paint", "painted", "paint"],
        correctAnswerIndex: 1,
        explanation: "Người nói đã mua sẵn sơn từ trước (có kế hoạch/dự định trước lúc nói), nên dùng 'am going to paint'."
      }
    ]
  },
  {
    id: "passive_voice",
    title: "Thể Bị Động (Passive Voice)",
    description: "Cấu trúc nhấn mạnh vào đối tượng chịu tác động của hành động. Bao gồm quy tắc 4 bước chuyển đổi và công thức bị động của các thì & động từ khuyết thiếu.",
    level: "Intermediate",
    formula: "Công thức tổng quát:\nChủ động (Active):   S + V + O\n                     │   │   │\n                     ▼   ▼   ▼\nBị động (Passive):   S + be + V3/V-ed (+ by + O)\n\n(Trong đó: 'be' chia theo đúng Thì của động từ V ở câu chủ động và hòa hợp với Chủ ngữ mới; V3/V-ed là Quá khứ phân từ).",
    usage: "• Dùng khi muốn nhấn mạnh vào đối tượng hoặc sự vật chịu tác động của hành động hơn là người thực hiện.\n• Dùng khi không biết rõ ai là người thực hiện hành động, hoặc người thực hiện không quan trọng/quá hiển nhiên (someone, people, they...).\n• Dùng trong văn viết học thuật, báo cáo khoa học, tin tức để tăng tính khách quan và trang trọng.",
    signals: "• Trong câu có cụm giới từ \"by + tân ngữ\" (by my mother, by Alexander Graham Bell, by the police...).\n• Chủ ngữ đứng đầu câu là sự vật, sự việc không thể tự thực hiện hành động của ngoại động từ (Ví dụ: The letter..., This house..., The road..., The rules...).\n• Các trạng từ chỉ thời gian của từng thì kết hợp với chủ ngữ chịu tác động.",
    detailedSections: [
      {
        title: "🔄 I. Các bước chuyển từ câu Chủ động sang câu Bị động",
        content: "Để chuyển một câu từ Chủ động (Active) sang Bị động (Passive), bạn thực hiện lần lượt theo 4 bước chuẩn sau:\n\n• Bước 1: Xác định 3 thành phần chính trong câu chủ động: Chủ ngữ (S), Động từ (V - kèm Thì của nó) và Tân ngữ (O).\n• Bước 2: Đưa Tân ngữ (O) của câu chủ động lên đầu câu làm Chủ ngữ mới (S mới) của câu bị động.\n• Bước 3: Biến đổi động từ chính thành dạng \"be + V3/V-ed\". Động từ \"be\" phải chia theo đúng Thì của câu chủ động và chia số ít/số nhiều theo Chủ ngữ mới.\n• Bước 4: Chuyển Chủ ngữ (S) ban đầu thành \"by + Tân ngữ mới (O mới)\" đặt sau động từ.\n\n📌 Quy tắc quan trọng cần nhớ:\n1. Vị trí trạng từ: [Nơi chốn] + by O + [Thời gian]\n   (Trạng từ chỉ nơi chốn đứng TRƯỚC \"by O\", trạng từ chỉ thời gian đứng SAU \"by O\").\n2. Lược bỏ \"by O\": Bỏ \"by people, by someone, by somebody, by anyone, by they/them\" vì chủ thể chung chung không xác định. Nếu là đại từ bất định phủ định (no one, nobody, nothing) thì phải đổi câu bị động sang thể phủ định.\n3. Bảng đổi Đại từ nhân xưng:\n   I ⇄ me  |  We ⇄ us  |  You ⇄ you  |  He ⇄ him  |  She ⇄ her  |  It ⇄ it  |  They ⇄ them",
        formula: "S(chủ động) + V(chia theo thì) + O(tân ngữ)\n➔ S(mới = O cũ) + be(chia theo thì) + V3/V-ed + (Nơi chốn) + (by O mới) + (Thời gian)",
        examples: [
          ["Ví dụ 1 (Phân tích 4 bước): Active: The chef prepares the meal every day. ➔ Passive: The meal is prepared by the chef every day.", "B1: S = The chef, V = prepares (HTĐ), O = the meal | B2: Đưa 'The meal' làm S mới | B3: HTĐ số ít ➔ 'is prepared' | B4: Thêm 'by the chef' trước 'every day' (Bữa ăn được chuẩn bị bởi đầu bếp mỗi ngày)."],
          ["Ví dụ 2 (Đổi đại từ + Nơi chốn & Thời gian): Active: She bought a laptop at this store yesterday. ➔ Passive: A laptop was bought at this store by her yesterday.", "Chú ý: 'at this store' (nơi chốn) đứng trước 'by her', còn 'yesterday' (thời gian) đứng cuối câu (Một chiếc laptop đã được cô ấy mua ở cửa hàng này hôm qua)."]
        ]
      },
      {
        title: "📌 1. Thể bị động với Thì Hiện tại đơn (Present Simple Passive)",
        content: "Dùng khi hành động bị động diễn ra thường xuyên, theo thói quen, lịch trình hoặc sự thật hiển nhiên ở hiện tại.",
        formula: "• Chủ động: S + V(s/es) + O\n• Bị động (+): S + am / is / are + V3/V-ed (+ by O)\n• Bị động (-): S + am / is / are + not + V3/V-ed (+ by O)\n• Bị động (?): Am / Is / Are + S + V3/V-ed (+ by O)?",
        examples: [
          ["Active: My mother waters these flowers every morning. ➔ Passive: These flowers are watered by my mother every morning.", "Những bông hoa này được mẹ tôi tưới vào mỗi buổi sáng."],
          ["Active: People speak English all over the world. ➔ Passive: English is spoken all over the world.", "Tiếng Anh được nói trên toàn thế giới (Lược bỏ 'by people')."],
          ["Active: Does he clean the room every day? ➔ Passive: Is the room cleaned by him every day?", "Căn phòng có được anh ấy dọn dẹp mỗi ngày không?"]
        ]
      },
      {
        title: "📌 2. Thể bị động với Thì Quá khứ đơn (Past Simple Passive)",
        content: "Dùng khi đối tượng chịu tác động của một hành động đã xảy ra và kết thúc hoàn toàn trong quá khứ.",
        formula: "• Chủ động: S + V2/V-ed + O\n• Bị động (+): S + was / were + V3/V-ed (+ by O)\n• Bị động (-): S + was / were + not (wasn't/weren't) + V3/V-ed (+ by O)\n• Bị động (?): Was / Were + S + V3/V-ed (+ by O)?",
        examples: [
          ["Active: Alexander Graham Bell invented the telephone in 1876. ➔ Passive: The telephone was invented by Alexander Graham Bell in 1876.", "Điện thoại được phát minh bởi Alexander Graham Bell vào năm 1876."],
          ["Active: Somebody stole my bicycle yesterday. ➔ Passive: My bicycle was stolen yesterday.", "Chiếc xe đạp của tôi đã bị đánh cắp ngày hôm qua (Lược bỏ 'by somebody')."],
          ["Active: Shakespeare wrote Hamlet. ➔ Passive: Hamlet was written by Shakespeare.", "Vở kịch Hamlet được viết bởi đại văn hào Shakespeare."]
        ]
      },
      {
        title: "📌 3. Thể bị động với Thì Hiện tại hoàn thành (Present Perfect Passive)",
        content: "Dùng khi hành động tác động lên đối tượng đã bắt đầu trong quá khứ, vừa mới hoàn tất hoặc kết quả vẫn còn lưu lại ở hiện tại.",
        formula: "• Chủ động: S + have / has + V3/V-ed + O\n• Bị động (+): S + have / has + been + V3/V-ed (+ by O)\n• Bị động (-): S + have / has + not + been + V3/V-ed (+ by O)\n• Bị động (?): Have / Has + S + been + V3/V-ed (+ by O)?",
        examples: [
          ["Active: The company has just launched a new smartphone. ➔ Passive: A new smartphone has just been launched by the company.", "Một mẫu điện thoại thông minh mới vừa được công ty ra mắt."],
          ["Active: They have cancelled all flights because of the storm. ➔ Passive: All flights have been cancelled because of the storm.", "Tất cả các chuyến bay đã bị hủy vì cơn bão."],
          ["Active: Have they sent the invitations yet? ➔ Passive: Have the invitations been sent yet?", "Những tấm thiệp mời đã được gửi đi chưa?"]
        ]
      },
      {
        title: "📌 4. Thể bị động với Thì Tương lai đơn (Future Simple Passive)",
        content: "Dùng khi hành động tác động lên đối tượng sẽ diễn ra trong tương lai.",
        formula: "• Chủ động: S + will + V_inf + O\n• Bị động (+): S + will + be + V3/V-ed (+ by O)\n• Bị động (-): S + will not (won't) + be + V3/V-ed (+ by O)\n• Bị động (?): Will + S + be + V3/V-ed (+ by O)?",
        examples: [
          ["Active: The director will sign the contract tomorrow. ➔ Passive: The contract will be signed by the director tomorrow.", "Bản hợp đồng sẽ được giám đốc ký vào ngày mai."],
          ["Active: They will announce the exam results next week. ➔ Passive: The exam results will be announced next week.", "Kết quả kỳ thi sẽ được công bố vào tuần tới."],
          ["Active: Will they hold the meeting online? ➔ Passive: Will the meeting be held online?", "Cuộc họp sẽ được tổ chức trực tuyến chứ?"]
        ]
      },
      {
        title: "📌 5. Thể bị động với Động từ khuyết thiếu (Modal Verbs Passive)",
        content: "Áp dụng cho các động từ khuyết thiếu (Modal Verbs) như: can, could, may, might, must, should, ought to, have to, used to, need...",
        formula: "• Hiện tại/Tương lai:\n  Chủ động: S + Modal Verb + V_inf + O\n  ➔ Bị động: S + Modal Verb + be + V3/V-ed (+ by O)\n\n• Quá khứ (Modal Perfect):\n  Chủ động: S + Modal Verb + have + V3/V-ed + O\n  ➔ Bị động: S + Modal Verb + have been + V3/V-ed (+ by O)",
        examples: [
          ["Active: You must finish this report before 5 PM. ➔ Passive: This report must be finished before 5 PM.", "Bản báo cáo này phải được hoàn thành trước 5 giờ chiều."],
          ["Active: Students should obey the school rules. ➔ Passive: The school rules should be obeyed by students.", "Nội quy nhà trường nên được học sinh tuân thủ."],
          ["Active: We can solve this problem easily. ➔ Passive: This problem can be solved easily.", "Vấn đề này có thể được giải quyết một cách dễ dàng."],
          ["Active: You have to wear a helmet on the motorbike. ➔ Passive: A helmet has to be worn on the motorbike.", "Mũ bảo hiểm phải được đội khi đi xe máy."]
        ]
      },
      {
        title: "📌 6. Thể bị động với các Thì Tiếp diễn, Quá khứ hoàn thành & Tương lai gần (Mở rộng)",
        content: "Ngoài 5 dạng trọng tâm trên, dưới đây là công thức tổng hợp các thì còn lại thường gặp trong đề thi:",
        formula: "• Hiện tại tiếp diễn (Present Continuous):\n  S + am/is/are + V-ing + O  ➔  S + am/is/are + BEING + V3/V-ed (+ by O)\n\n• Quá khứ tiếp diễn (Past Continuous):\n  S + was/were + V-ing + O   ➔  S + was/were + BEING + V3/V-ed (+ by O)\n\n• Quá khứ hoàn thành (Past Perfect):\n  S + had + V3/V-ed + O      ➔  S + had + BEEN + V3/V-ed (+ by O)\n\n• Tương lai gần (Be going to):\n  S + am/is/are going to + V_inf + O  ➔  S + am/is/are going to + BE + V3/V-ed (+ by O)",
        examples: [
          ["HT tiếp diễn: Workers are repairing the bridge now. ➔ The bridge is being repaired by workers now.", "Cây cầu đang được các công nhân sửa chữa ngay lúc này."],
          ["QK tiếp diễn: He was washing the car at 4 PM yesterday. ➔ The car was being washed at 4 PM yesterday.", "Chiếc ô tô đang được rửa vào lúc 4 giờ chiều hôm qua."],
          ["QK hoàn thành: They had prepared dinner before we came. ➔ Dinner had been prepared before we came.", "Bữa tối đã được chuẩn bị xong trước khi chúng tôi đến."],
          ["Tương lai gần: We are going to build a new library. ➔ A new library is going to be built.", "Một thư viện mới sắp được xây dựng."]
        ]
      }
    ],
    examples: [
      ["This room is cleaned every day.", "Căn phòng này được dọn dẹp mỗi ngày (Bị động Hiện tại đơn)."],
      ["The telephone was invented by Alexander Graham Bell.", "Điện thoại được phát minh bởi Alexander Graham Bell (Bị động Quá khứ đơn)."],
      ["My bicycle has been stolen!", "Chiếc xe đạp của tôi đã bị trộm mất rồi! (Bị động Hiện tại hoàn thành)."],
      ["The contract will be signed tomorrow.", "Bản hợp đồng sẽ được ký vào ngày mai (Bị động Tương lai đơn)."],
      ["Traffic rules must be obeyed by everyone.", "Luật giao thông phải được mọi người tuân thủ (Bị động Động từ khuyết thiếu)."]
    ],
    quiz: [
      {
        question: "English _______ (speak) all over the world.",
        options: ["speaks", "is spoken", "was spoken", "speaking"],
        correctAnswerIndex: 1,
        explanation: "Tiếng Anh không tự nói được mà phải được nói (bị động). Ở hiện tại đơn bị động, ta dùng 'am/is/are + V3', do đó 'is spoken' là đáp án đúng."
      },
      {
        question: "The package _______ (deliver) yesterday.",
        options: ["was delivered", "delivered", "is delivered", "has delivered"],
        correctAnswerIndex: 0,
        explanation: "Câu bị động ở thì quá khứ đơn (có từ 'yesterday') dùng cấu trúc 'was/were + V3/ed'. 'The package' là số ít nên dùng 'was delivered'."
      },
      {
        question: "Three new schools _______ (build) in this city since 2022.",
        options: ["built", "were built", "have been built", "will be built"],
        correctAnswerIndex: 2,
        explanation: "Dấu hiệu 'since 2022' là thì Hiện tại hoàn thành. Chủ ngữ 'Three new schools' là vật chịu tác động (số nhiều) nên dùng bị động HTHT: 'have been built'."
      },
      {
        question: "The final decision _______ (make) by the manager tomorrow.",
        options: ["will make", "is made", "will be made", "was made"],
        correctAnswerIndex: 2,
        explanation: "Dấu hiệu 'tomorrow' (Tương lai đơn) + 'by the manager' (Bị động) ➔ công thức 'will + be + V3/ed' = 'will be made'."
      },
      {
        question: "This medicine must _______ (keep) out of reach of children.",
        options: ["keep", "be kept", "kept", "being kept"],
        correctAnswerIndex: 1,
        explanation: "Bị động với động từ khuyết thiếu 'must': Modal Verb + be + V3/ed ➔ 'must be kept' (Thuốc này phải được để xa tầm tay trẻ em)."
      }
    ]
  },
  {
    id: "relative_clauses",
    title: "Mệnh Đề Quan Hệ (Relative Clauses)",
    description: "Mệnh đề bổ trợ thông tin cho danh từ đứng trước bằng các đại từ quan hệ Who, Whom, Which, That, Whose.",
    level: "Advanced",
    formula: "N (người) + WHO / WHOM / WHOSE + S + V\nN (vật) + WHICH / THAT + S + V\nN (nơi chốn/thời gian/lý do) + WHERE / WHEN / WHY + S + V",
    usage: "• WHO: thay thế cho danh từ chỉ người đóng vai trò chủ ngữ.\n• WHOM: thay thế cho danh từ chỉ người đóng vai trò tân ngữ.\n• WHICH: thay thế cho danh từ chỉ vật, sự việc.\n• THAT: thay thế cho cả người lẫn vật trong mệnh đề quan hệ xác định (không dùng sau dấu phẩy hoặc giới từ).\n• WHOSE: chỉ sự sở hữu của người hoặc vật (Whose + N).",
    signals: "• Phía trước chỗ trống là danh từ chỉ người (the man, the woman, the student...) hoặc chỉ vật (the book, the house, the car...).\n• Nếu có dấu phẩy (,) ngăn cách mệnh đề chính và mệnh đề phụ (Mệnh đề quan hệ không xác định) ➔ KHÔNG được dùng 'THAT'.\n• Nếu phía sau chỗ trống là một Danh từ thuộc sở hữu của danh từ phía trước ➔ dùng 'WHOSE'.",
    detailedSections: [],
    examples: [
      ["The man who called you yesterday is my uncle.", "Người đàn ông gọi cho bạn hôm qua là chú của tôi."],
      ["The book which you lent me is very interesting.", "Cuốn sách bạn cho tôi mượn rất thú vị."],
      ["She is the girl whose dog was lost.", "Cô ấy là cô gái có chú chó bị thất lạc."]
    ],
    quiz: [
      {
        question: "The woman _______ lives next door is a doctor.",
        options: ["whom", "which", "who", "whose"],
        correctAnswerIndex: 2,
        explanation: "Đại từ quan hệ bổ nghĩa cho danh từ chỉ người 'The woman' làm chủ ngữ trong mệnh đề quan hệ, do đó ta dùng 'who'."
      },
      {
        question: "The car _______ he bought is very expensive.",
        options: ["who", "which", "whose", "whom"],
        correctAnswerIndex: 1,
        explanation: "Đại từ quan hệ bổ nghĩa cho danh từ chỉ vật 'The car' nên ta dùng 'which'."
      }
    ]
  }
];
