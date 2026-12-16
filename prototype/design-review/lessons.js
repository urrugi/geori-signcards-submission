/* Lesson browsing uses the existing Android catalog. Only lesson 1 is playable. */
const LESSONS = [
  {
    "id": "food-find",
    "topic": "food",
    "title": "Finding somewhere to eat",
    "image": "assets/word_000.webp",
    "words": [
      {
        "korean": "분식",
        "meaning": "Korean snack food"
      },
      {
        "korean": "식당",
        "meaning": "Restaurant"
      },
      {
        "korean": "커피",
        "meaning": "Coffee"
      },
      {
        "korean": "빵집",
        "meaning": "Bakery"
      },
      {
        "korean": "음식",
        "meaning": "Food"
      },
      {
        "korean": "영업중",
        "meaning": "Open for business"
      },
      {
        "korean": "휴무",
        "meaning": "Closed / day off"
      },
      {
        "korean": "영업시간",
        "meaning": "Business hours"
      },
      {
        "korean": "준비 중",
        "meaning": "Preparing / on a break"
      },
      {
        "korean": "만석",
        "meaning": "Full"
      }
    ]
  },
  {
    "id": "food-order",
    "topic": "food",
    "title": "Ordering at a restaurant",
    "image": "assets/word_007.webp",
    "words": [
      {
        "korean": "메뉴",
        "meaning": "Menu"
      },
      {
        "korean": "주문",
        "meaning": "Order"
      },
      {
        "korean": "예약",
        "meaning": "Reservation"
      },
      {
        "korean": "대기",
        "meaning": "Waiting"
      },
      {
        "korean": "주문 마감",
        "meaning": "Last orders / ordering closed"
      },
      {
        "korean": "품절",
        "meaning": "Out of stock"
      },
      {
        "korean": "인분",
        "meaning": "Servings"
      },
      {
        "korean": "추가 주문",
        "meaning": "Additional order"
      },
      {
        "korean": "1인 1메뉴",
        "meaning": "One menu item per person"
      },
      {
        "korean": "매장 이용",
        "meaning": "Dine-in"
      }
    ]
  },
  {
    "id": "food-meals",
    "topic": "food",
    "title": "Rice and Korean main dishes",
    "image": "assets/word_013.webp",
    "words": [
      {
        "korean": "김밥",
        "meaning": "Gimbap"
      },
      {
        "korean": "공깃밥",
        "meaning": "A bowl of plain rice"
      },
      {
        "korean": "곱빼기",
        "meaning": "A larger portion"
      },
      {
        "korean": "김치",
        "meaning": "Kimchi"
      },
      {
        "korean": "비빔밥",
        "meaning": "Bibimbap"
      },
      {
        "korean": "불고기",
        "meaning": "Bulgogi"
      },
      {
        "korean": "삼겹살",
        "meaning": "Pork belly"
      },
      {
        "korean": "갈비",
        "meaning": "Ribs"
      },
      {
        "korean": "순두부",
        "meaning": "Soft tofu"
      },
      {
        "korean": "된장찌개",
        "meaning": "Soybean paste stew"
      }
    ]
  },
  {
    "id": "food-snacks",
    "topic": "food",
    "title": "Noodles and quick meals",
    "image": "assets/word_000.webp",
    "words": [
      {
        "korean": "분식",
        "meaning": "Korean snack food"
      },
      {
        "korean": "국수",
        "meaning": "Noodles"
      },
      {
        "korean": "냉면",
        "meaning": "Cold noodles"
      },
      {
        "korean": "만두",
        "meaning": "Korean dumplings"
      },
      {
        "korean": "떡볶이",
        "meaning": "Tteokbokki"
      },
      {
        "korean": "튀김",
        "meaning": "Fried snacks"
      },
      {
        "korean": "죽",
        "meaning": "Rice porridge"
      },
      {
        "korean": "국물",
        "meaning": "Broth"
      },
      {
        "korean": "소스",
        "meaning": "Sauce"
      },
      {
        "korean": "반찬",
        "meaning": "Side dishes"
      }
    ]
  },
  {
    "id": "food-drinks",
    "topic": "food",
    "title": "Choosing a drink",
    "image": "assets/word_010.webp",
    "words": [
      {
        "korean": "물",
        "meaning": "Water"
      },
      {
        "korean": "음료",
        "meaning": "Drinks"
      },
      {
        "korean": "탄산음료",
        "meaning": "Soft drinks"
      },
      {
        "korean": "생수",
        "meaning": "Bottled drinking water"
      },
      {
        "korean": "얼음",
        "meaning": "Ice"
      },
      {
        "korean": "따뜻한",
        "meaning": "Hot or warm"
      },
      {
        "korean": "차가운",
        "meaning": "Cold"
      },
      {
        "korean": "설탕",
        "meaning": "Sugar"
      },
      {
        "korean": "시럽",
        "meaning": "Syrup"
      },
      {
        "korean": "식수",
        "meaning": "Drinking water"
      }
    ]
  },
  {
    "id": "food-table",
    "topic": "food",
    "title": "Using the café and dining area",
    "image": "assets/word_005.webp",
    "words": [
      {
        "korean": "포장",
        "meaning": "Takeout"
      },
      {
        "korean": "배달",
        "meaning": "Delivery"
      },
      {
        "korean": "셀프",
        "meaning": "Self-service"
      },
      {
        "korean": "반납",
        "meaning": "Return / drop-off"
      },
      {
        "korean": "빨대",
        "meaning": "A drinking straw"
      },
      {
        "korean": "냅킨",
        "meaning": "A napkin"
      },
      {
        "korean": "일회용품",
        "meaning": "Disposable items"
      },
      {
        "korean": "식기 반납",
        "meaning": "Return used dishes"
      },
      {
        "korean": "식사",
        "meaning": "A meal"
      },
      {
        "korean": "후식",
        "meaning": "Dessert after a meal"
      }
    ]
  },
  {
    "id": "food-ingredients",
    "topic": "food",
    "title": "Reading ingredient names",
    "image": "assets/word_011.webp",
    "words": [
      {
        "korean": "고기",
        "meaning": "Meat"
      },
      {
        "korean": "돼지고기",
        "meaning": "Pork"
      },
      {
        "korean": "소고기",
        "meaning": "Beef"
      },
      {
        "korean": "닭고기",
        "meaning": "Chicken meat"
      },
      {
        "korean": "해산물",
        "meaning": "Seafood"
      },
      {
        "korean": "새우",
        "meaning": "Shrimp"
      },
      {
        "korean": "우유",
        "meaning": "Milk"
      },
      {
        "korean": "계란",
        "meaning": "Egg"
      },
      {
        "korean": "땅콩",
        "meaning": "Peanut"
      },
      {
        "korean": "밀",
        "meaning": "Wheat"
      }
    ]
  },
  {
    "id": "food-diet",
    "topic": "food",
    "title": "Dietary needs and spice levels",
    "image": "assets/word_099.webp",
    "words": [
      {
        "korean": "채식",
        "meaning": "Vegetarian diet"
      },
      {
        "korean": "비건",
        "meaning": "Vegan"
      },
      {
        "korean": "알레르기",
        "meaning": "Allergy"
      },
      {
        "korean": "원산지",
        "meaning": "Country or region of origin"
      },
      {
        "korean": "덜 맵게",
        "meaning": "Less spicy"
      },
      {
        "korean": "맵기 조절",
        "meaning": "Adjustable spice level"
      },
      {
        "korean": "고수",
        "meaning": "Cilantro"
      },
      {
        "korean": "마늘",
        "meaning": "Garlic"
      },
      {
        "korean": "매운맛",
        "meaning": "Spicy flavor"
      },
      {
        "korean": "대두",
        "meaning": "Soybeans"
      }
    ]
  },
  {
    "id": "food-seafood",
    "topic": "food",
    "title": "Checking what is in a dish",
    "image": "assets/word_093.webp",
    "words": [
      {
        "korean": "해산물",
        "meaning": "Seafood"
      },
      {
        "korean": "새우",
        "meaning": "Shrimp"
      },
      {
        "korean": "조개류",
        "meaning": "Shellfish"
      },
      {
        "korean": "오징어",
        "meaning": "Squid"
      },
      {
        "korean": "고수",
        "meaning": "Cilantro"
      },
      {
        "korean": "마늘",
        "meaning": "Garlic"
      },
      {
        "korean": "양파",
        "meaning": "Onion"
      },
      {
        "korean": "소스",
        "meaning": "Sauce"
      }
    ]
  },
  {
    "id": "transport-station",
    "topic": "transport",
    "title": "Finding your way in a station",
    "image": "assets/word_030.webp",
    "words": [
      {
        "korean": "출구",
        "meaning": "Exit"
      },
      {
        "korean": "입구",
        "meaning": "Entrance"
      },
      {
        "korean": "지하철",
        "meaning": "Subway"
      },
      {
        "korean": "역",
        "meaning": "Station"
      },
      {
        "korean": "환승",
        "meaning": "Transfer"
      },
      {
        "korean": "엘리베이터",
        "meaning": "Elevator"
      },
      {
        "korean": "계단",
        "meaning": "Stairs"
      },
      {
        "korean": "승강장",
        "meaning": "Platform"
      },
      {
        "korean": "정류장",
        "meaning": "Bus stop"
      },
      {
        "korean": "화장실",
        "meaning": "Restroom"
      }
    ]
  },
  {
    "id": "transport-ticket",
    "topic": "transport",
    "title": "Tickets and transport cards",
    "image": "assets/word_038.webp",
    "words": [
      {
        "korean": "표",
        "meaning": "Ticket"
      },
      {
        "korean": "매표소",
        "meaning": "Ticket office"
      },
      {
        "korean": "카드",
        "meaning": "Payment card"
      },
      {
        "korean": "현금",
        "meaning": "Cash"
      },
      {
        "korean": "영수증",
        "meaning": "Receipt"
      },
      {
        "korean": "교통카드",
        "meaning": "Transit card"
      },
      {
        "korean": "충전",
        "meaning": "Top-up / charging"
      },
      {
        "korean": "잔액",
        "meaning": "Remaining balance"
      },
      {
        "korean": "운임",
        "meaning": "Fare"
      },
      {
        "korean": "발권",
        "meaning": "Ticket issuing"
      }
    ]
  },
  {
    "id": "transport-platform",
    "topic": "transport",
    "title": "Choosing the right platform",
    "image": "assets/word_076.webp",
    "words": [
      {
        "korean": "타는 곳",
        "meaning": "Boarding area"
      },
      {
        "korean": "내리는 곳",
        "meaning": "Where to get off"
      },
      {
        "korean": "방향",
        "meaning": "Direction"
      },
      {
        "korean": "다음 역",
        "meaning": "Next station"
      },
      {
        "korean": "이번 역",
        "meaning": "This station"
      },
      {
        "korean": "상행",
        "meaning": "Upbound direction"
      },
      {
        "korean": "하행",
        "meaning": "Downbound direction"
      },
      {
        "korean": "노선도",
        "meaning": "Route map"
      },
      {
        "korean": "반대편",
        "meaning": "Opposite side"
      },
      {
        "korean": "승차 위치",
        "meaning": "Boarding location"
      }
    ]
  },
  {
    "id": "transport-train",
    "topic": "transport",
    "title": "Reading train information",
    "image": "assets/word_102.webp",
    "words": [
      {
        "korean": "출발",
        "meaning": "Departure"
      },
      {
        "korean": "도착",
        "meaning": "Arrival"
      },
      {
        "korean": "열차",
        "meaning": "Train"
      },
      {
        "korean": "승차권",
        "meaning": "Travel ticket"
      },
      {
        "korean": "개찰구",
        "meaning": "Ticket gate"
      },
      {
        "korean": "급행",
        "meaning": "Express service"
      },
      {
        "korean": "일반",
        "meaning": "Regular service"
      },
      {
        "korean": "막차",
        "meaning": "Last service of the day"
      },
      {
        "korean": "첫차",
        "meaning": "First service of the day"
      },
      {
        "korean": "종점",
        "meaning": "Last stop"
      }
    ]
  },
  {
    "id": "transport-airport",
    "topic": "transport",
    "title": "Getting through the airport",
    "image": "assets/word_037.webp",
    "words": [
      {
        "korean": "공항",
        "meaning": "Airport"
      },
      {
        "korean": "출국",
        "meaning": "Departure from a country"
      },
      {
        "korean": "입국",
        "meaning": "Entry into a country"
      },
      {
        "korean": "수하물",
        "meaning": "Baggage"
      },
      {
        "korean": "탑승구",
        "meaning": "Boarding gate"
      },
      {
        "korean": "여권",
        "meaning": "Passport"
      },
      {
        "korean": "공항철도",
        "meaning": "Airport railroad"
      },
      {
        "korean": "공항버스",
        "meaning": "Airport bus"
      },
      {
        "korean": "보관함",
        "meaning": "Storage locker"
      },
      {
        "korean": "짐 보관",
        "meaning": "Luggage storage"
      }
    ]
  },
  {
    "id": "transport-bus",
    "topic": "transport",
    "title": "Taking buses and finding seats",
    "image": "assets/word_034.webp",
    "words": [
      {
        "korean": "버스",
        "meaning": "Bus"
      },
      {
        "korean": "택시",
        "meaning": "Taxi"
      },
      {
        "korean": "고속버스",
        "meaning": "Express intercity bus"
      },
      {
        "korean": "시외버스",
        "meaning": "Intercity bus"
      },
      {
        "korean": "시내버스",
        "meaning": "City bus"
      },
      {
        "korean": "승차",
        "meaning": "Boarding"
      },
      {
        "korean": "하차",
        "meaning": "Getting off"
      },
      {
        "korean": "교통약자석",
        "meaning": "Priority seat"
      },
      {
        "korean": "임산부 배려석",
        "meaning": "Seat reserved for pregnant passengers"
      },
      {
        "korean": "정차",
        "meaning": "Stops here"
      }
    ]
  },
  {
    "id": "transport-walk",
    "topic": "transport",
    "title": "Walking around the neighborhood",
    "image": "assets/word_032.webp",
    "words": [
      {
        "korean": "주차장",
        "meaning": "Parking"
      },
      {
        "korean": "도보",
        "meaning": "On foot"
      },
      {
        "korean": "횡단보도",
        "meaning": "Pedestrian crossing"
      },
      {
        "korean": "일방통행",
        "meaning": "One-way traffic"
      },
      {
        "korean": "건너편",
        "meaning": "Across the street"
      },
      {
        "korean": "직진",
        "meaning": "Go straight"
      },
      {
        "korean": "좌회전",
        "meaning": "Turn left"
      },
      {
        "korean": "우회전",
        "meaning": "Turn right"
      },
      {
        "korean": "보행자",
        "meaning": "Pedestrians"
      },
      {
        "korean": "반대편",
        "meaning": "Opposite side"
      }
    ]
  },
  {
    "id": "transport-changes",
    "topic": "transport",
    "title": "Delays and service changes",
    "image": "assets/word_188.webp",
    "words": [
      {
        "korean": "지연",
        "meaning": "Delay"
      },
      {
        "korean": "운행 중지",
        "meaning": "Service suspended"
      },
      {
        "korean": "무정차",
        "meaning": "Does not stop"
      },
      {
        "korean": "종점",
        "meaning": "Last stop"
      },
      {
        "korean": "다음 역",
        "meaning": "Next station"
      },
      {
        "korean": "이번 역",
        "meaning": "This station"
      },
      {
        "korean": "상행",
        "meaning": "Upbound direction"
      },
      {
        "korean": "하행",
        "meaning": "Downbound direction"
      }
    ]
  },
  {
    "id": "shopping-shops",
    "topic": "shopping",
    "title": "Recognizing neighborhood shops",
    "image": "assets/word_015.webp",
    "words": [
      {
        "korean": "약국",
        "meaning": "Pharmacy"
      },
      {
        "korean": "편의점",
        "meaning": "Convenience store"
      },
      {
        "korean": "마트",
        "meaning": "Supermarket"
      },
      {
        "korean": "서점",
        "meaning": "Bookstore"
      },
      {
        "korean": "세탁소",
        "meaning": "Laundry / dry cleaner"
      },
      {
        "korean": "미용실",
        "meaning": "Hair salon"
      },
      {
        "korean": "은행",
        "meaning": "Bank"
      },
      {
        "korean": "시장",
        "meaning": "Market"
      },
      {
        "korean": "꽃집",
        "meaning": "Flower shop"
      },
      {
        "korean": "안경",
        "meaning": "Glasses"
      }
    ]
  },
  {
    "id": "shopping-offers",
    "topic": "shopping",
    "title": "Products and special offers",
    "image": "assets/word_025.webp",
    "words": [
      {
        "korean": "옷",
        "meaning": "Clothes"
      },
      {
        "korean": "신발",
        "meaning": "Shoes"
      },
      {
        "korean": "화장품",
        "meaning": "Cosmetics"
      },
      {
        "korean": "문구",
        "meaning": "Stationery"
      },
      {
        "korean": "할인",
        "meaning": "Discount"
      },
      {
        "korean": "정가",
        "meaning": "Regular price"
      },
      {
        "korean": "특가",
        "meaning": "Special price"
      },
      {
        "korean": "묶음 할인",
        "meaning": "Bundle discount"
      },
      {
        "korean": "별도 구매",
        "meaning": "Sold separately"
      },
      {
        "korean": "증정",
        "meaning": "Complimentary item"
      }
    ]
  },
  {
    "id": "shopping-fitting",
    "topic": "shopping",
    "title": "Trying clothes and checking stock",
    "image": "assets/word_219.webp",
    "words": [
      {
        "korean": "봉투",
        "meaning": "A bag"
      },
      {
        "korean": "쇼핑백",
        "meaning": "A shopping bag"
      },
      {
        "korean": "사이즈",
        "meaning": "Size"
      },
      {
        "korean": "탈의실",
        "meaning": "Fitting room"
      },
      {
        "korean": "시착",
        "meaning": "Trying on clothes"
      },
      {
        "korean": "재고",
        "meaning": "Stock availability"
      },
      {
        "korean": "진열 상품",
        "meaning": "Display item"
      },
      {
        "korean": "새 상품",
        "meaning": "New unused item"
      },
      {
        "korean": "품절 임박",
        "meaning": "Almost sold out"
      },
      {
        "korean": "가격",
        "meaning": "Price"
      }
    ]
  },
  {
    "id": "shopping-pay",
    "topic": "shopping",
    "title": "Paying at the checkout",
    "image": "assets/word_009.webp",
    "words": [
      {
        "korean": "계산",
        "meaning": "Payment"
      },
      {
        "korean": "결제",
        "meaning": "Payment"
      },
      {
        "korean": "카드",
        "meaning": "Payment card"
      },
      {
        "korean": "현금",
        "meaning": "Cash"
      },
      {
        "korean": "영수증",
        "meaning": "Receipt"
      },
      {
        "korean": "계산대",
        "meaning": "Checkout counter"
      },
      {
        "korean": "현금만 가능",
        "meaning": "Cash only"
      },
      {
        "korean": "카드 결제 가능",
        "meaning": "Card payments accepted"
      },
      {
        "korean": "간편 결제",
        "meaning": "Mobile or quick payment"
      },
      {
        "korean": "부가세 포함",
        "meaning": "VAT included"
      }
    ]
  },
  {
    "id": "shopping-refund",
    "topic": "shopping",
    "title": "Exchanges and tax refunds",
    "image": "assets/word_083.webp",
    "words": [
      {
        "korean": "환불",
        "meaning": "Refund"
      },
      {
        "korean": "환전",
        "meaning": "Currency exchange"
      },
      {
        "korean": "면세",
        "meaning": "Duty-free"
      },
      {
        "korean": "세금 환급",
        "meaning": "Tax refund"
      },
      {
        "korean": "교환",
        "meaning": "Exchange"
      },
      {
        "korean": "교환 불가",
        "meaning": "Exchanges not accepted"
      },
      {
        "korean": "면세점",
        "meaning": "Duty-free shop"
      },
      {
        "korean": "환급 창구",
        "meaning": "Refund counter"
      },
      {
        "korean": "구매 한도",
        "meaning": "Purchase limit"
      },
      {
        "korean": "구매 영수증",
        "meaning": "Purchase receipt"
      }
    ]
  },
  {
    "id": "shopping-labels",
    "topic": "shopping",
    "title": "Reading package labels",
    "image": "assets/word_236.webp",
    "words": [
      {
        "korean": "포장비",
        "meaning": "Packaging fee"
      },
      {
        "korean": "소비기한",
        "meaning": "Use-by date"
      },
      {
        "korean": "제조일자",
        "meaning": "Manufacturing date"
      },
      {
        "korean": "보관 방법",
        "meaning": "Storage instructions"
      },
      {
        "korean": "냉장 보관",
        "meaning": "Keep refrigerated"
      },
      {
        "korean": "냉동 보관",
        "meaning": "Keep frozen"
      },
      {
        "korean": "개봉 후",
        "meaning": "After opening"
      },
      {
        "korean": "원산지",
        "meaning": "Country or region of origin"
      }
    ]
  },
  {
    "id": "stay-checkin",
    "topic": "stay",
    "title": "Arriving at your accommodation",
    "image": "assets/word_087.webp",
    "words": [
      {
        "korean": "호텔",
        "meaning": "Hotel"
      },
      {
        "korean": "프런트",
        "meaning": "Front desk"
      },
      {
        "korean": "짐 보관",
        "meaning": "Luggage storage"
      },
      {
        "korean": "접수",
        "meaning": "Registration / reception"
      },
      {
        "korean": "번호표",
        "meaning": "Queue ticket"
      },
      {
        "korean": "객실",
        "meaning": "Guest room"
      },
      {
        "korean": "체크인",
        "meaning": "Check-in"
      },
      {
        "korean": "체크아웃",
        "meaning": "Check-out"
      },
      {
        "korean": "조식",
        "meaning": "Breakfast"
      },
      {
        "korean": "객실 번호",
        "meaning": "Room number"
      }
    ]
  },
  {
    "id": "stay-charges",
    "topic": "stay",
    "title": "Reservations and room charges",
    "image": "assets/word_049.webp",
    "words": [
      {
        "korean": "예약",
        "meaning": "Reservation"
      },
      {
        "korean": "무료",
        "meaning": "Free of charge"
      },
      {
        "korean": "유료",
        "meaning": "Fee required"
      },
      {
        "korean": "숙박",
        "meaning": "Overnight accommodation"
      },
      {
        "korean": "숙박 요금",
        "meaning": "Accommodation rate"
      },
      {
        "korean": "연박",
        "meaning": "Consecutive-night stay"
      },
      {
        "korean": "추가 요금",
        "meaning": "Additional charge"
      },
      {
        "korean": "보증금",
        "meaning": "Refundable deposit"
      },
      {
        "korean": "여권",
        "meaning": "Passport"
      },
      {
        "korean": "영업시간",
        "meaning": "Business hours"
      }
    ]
  },
  {
    "id": "stay-room",
    "topic": "stay",
    "title": "Finding room facilities",
    "image": "assets/word_244.webp",
    "words": [
      {
        "korean": "세탁실",
        "meaning": "Laundry room"
      },
      {
        "korean": "공용 주방",
        "meaning": "Shared kitchen"
      },
      {
        "korean": "냉난방",
        "meaning": "Heating and cooling"
      },
      {
        "korean": "정수기",
        "meaning": "Water purifier or dispenser"
      },
      {
        "korean": "출입문",
        "meaning": "Entrance or exit door"
      },
      {
        "korean": "비밀번호",
        "meaning": "Passcode"
      },
      {
        "korean": "열쇠",
        "meaning": "A key"
      },
      {
        "korean": "침구",
        "meaning": "Bedding"
      },
      {
        "korean": "수건",
        "meaning": "A towel"
      },
      {
        "korean": "샤워실",
        "meaning": "Shower room"
      }
    ]
  },
  {
    "id": "stay-shared",
    "topic": "stay",
    "title": "Shared spaces and quiet hours",
    "image": "assets/word_044.webp",
    "words": [
      {
        "korean": "화장실",
        "meaning": "Restroom"
      },
      {
        "korean": "사용 중",
        "meaning": "In use"
      },
      {
        "korean": "고장",
        "meaning": "Out of order"
      },
      {
        "korean": "청소 중",
        "meaning": "Cleaning in progress"
      },
      {
        "korean": "온수",
        "meaning": "Hot water"
      },
      {
        "korean": "냉수",
        "meaning": "Cold water"
      },
      {
        "korean": "공용",
        "meaning": "Shared use"
      },
      {
        "korean": "전용",
        "meaning": "Exclusive use"
      },
      {
        "korean": "소등",
        "meaning": "Lights out"
      },
      {
        "korean": "정숙",
        "meaning": "Please keep quiet"
      }
    ]
  },
  {
    "id": "stay-public",
    "topic": "stay",
    "title": "Public facilities and waste sorting",
    "image": "assets/word_126.webp",
    "words": [
      {
        "korean": "남자",
        "meaning": "Men / male"
      },
      {
        "korean": "여자",
        "meaning": "Women / female"
      },
      {
        "korean": "장애인",
        "meaning": "Person with a disability"
      },
      {
        "korean": "휠체어",
        "meaning": "Wheelchair"
      },
      {
        "korean": "수유실",
        "meaning": "Baby feeding room"
      },
      {
        "korean": "유모차",
        "meaning": "Stroller"
      },
      {
        "korean": "재활용",
        "meaning": "Recycling"
      },
      {
        "korean": "분리수거",
        "meaning": "Waste sorting"
      },
      {
        "korean": "쓰레기통",
        "meaning": "Trash bin"
      }
    ]
  },
  {
    "id": "visit-plan",
    "topic": "tourism",
    "title": "Planning a visit",
    "image": "assets/word_048.webp",
    "words": [
      {
        "korean": "환영",
        "meaning": "Welcome"
      },
      {
        "korean": "안내",
        "meaning": "Information"
      },
      {
        "korean": "문의",
        "meaning": "Inquiry"
      },
      {
        "korean": "관광안내소",
        "meaning": "Tourist information center"
      },
      {
        "korean": "입장료",
        "meaning": "Admission fee"
      },
      {
        "korean": "관람 시간",
        "meaning": "Visiting hours"
      },
      {
        "korean": "휴관일",
        "meaning": "Closed days"
      },
      {
        "korean": "촬영 금지",
        "meaning": "No photography or filming"
      },
      {
        "korean": "관람",
        "meaning": "Viewing or visiting"
      },
      {
        "korean": "안내도",
        "meaning": "Visitor map"
      }
    ]
  },
  {
    "id": "visit-events",
    "topic": "tourism",
    "title": "Exhibitions and performances",
    "image": "assets/word_273.webp",
    "words": [
      {
        "korean": "체험",
        "meaning": "Hands-on experience"
      },
      {
        "korean": "전시",
        "meaning": "Exhibition"
      },
      {
        "korean": "공연",
        "meaning": "Performance"
      },
      {
        "korean": "입장",
        "meaning": "Admission or entry"
      },
      {
        "korean": "퇴장",
        "meaning": "Leaving the venue"
      },
      {
        "korean": "재입장 불가",
        "meaning": "No re-entry"
      },
      {
        "korean": "예약 필수",
        "meaning": "Reservation required"
      },
      {
        "korean": "현장 구매",
        "meaning": "Buy at the venue"
      },
      {
        "korean": "예약",
        "meaning": "Reservation"
      },
      {
        "korean": "매진",
        "meaning": "Sold out"
      }
    ]
  },
  {
    "id": "visit-services",
    "topic": "tourism",
    "title": "Tours and visitor services",
    "image": "assets/word_282.webp",
    "words": [
      {
        "korean": "해설",
        "meaning": "Guided commentary"
      },
      {
        "korean": "오디오 가이드",
        "meaning": "Audio guide"
      },
      {
        "korean": "대여",
        "meaning": "Rental"
      },
      {
        "korean": "반납 시간",
        "meaning": "Return time"
      },
      {
        "korean": "기념품",
        "meaning": "Souvenirs"
      },
      {
        "korean": "집결지",
        "meaning": "Meeting point"
      },
      {
        "korean": "무료",
        "meaning": "Free of charge"
      },
      {
        "korean": "유료",
        "meaning": "Fee required"
      },
      {
        "korean": "짐 보관",
        "meaning": "Luggage storage"
      },
      {
        "korean": "보관함",
        "meaning": "Storage locker"
      }
    ]
  },
  {
    "id": "safety-help",
    "topic": "safety",
    "title": "Finding help in an emergency",
    "image": "assets/word_015.webp",
    "words": [
      {
        "korean": "약국",
        "meaning": "Pharmacy"
      },
      {
        "korean": "병원",
        "meaning": "Hospital"
      },
      {
        "korean": "응급실",
        "meaning": "Emergency department"
      },
      {
        "korean": "경찰서",
        "meaning": "Police station"
      },
      {
        "korean": "분실물",
        "meaning": "Lost property"
      },
      {
        "korean": "비상벨",
        "meaning": "Emergency alarm button"
      },
      {
        "korean": "심장충격기",
        "meaning": "Automated external defibrillator"
      },
      {
        "korean": "비상 연락처",
        "meaning": "Emergency contact information"
      },
      {
        "korean": "구조 요청",
        "meaning": "Request for rescue"
      },
      {
        "korean": "안내",
        "meaning": "Information"
      }
    ]
  },
  {
    "id": "safety-exits",
    "topic": "safety",
    "title": "Exits and safety notices",
    "image": "assets/word_045.webp",
    "words": [
      {
        "korean": "금연",
        "meaning": "No smoking"
      },
      {
        "korean": "주의",
        "meaning": "Caution"
      },
      {
        "korean": "위험",
        "meaning": "Danger"
      },
      {
        "korean": "출입금지",
        "meaning": "No entry"
      },
      {
        "korean": "비상구",
        "meaning": "Emergency exit"
      },
      {
        "korean": "소화기",
        "meaning": "Fire extinguisher"
      },
      {
        "korean": "대피",
        "meaning": "Evacuation"
      },
      {
        "korean": "미끄럼 주의",
        "meaning": "Caution: slippery"
      },
      {
        "korean": "공사 중",
        "meaning": "Construction in progress"
      },
      {
        "korean": "통행 금지",
        "meaning": "No passage"
      }
    ]
  },
  {
    "id": "safety-warnings",
    "topic": "safety",
    "title": "Recognizing warning signs",
    "image": "assets/word_290.webp",
    "words": [
      {
        "korean": "접근 금지",
        "meaning": "Keep away"
      },
      {
        "korean": "낙하물 주의",
        "meaning": "Beware of falling objects"
      },
      {
        "korean": "안전선",
        "meaning": "Safety line"
      },
      {
        "korean": "추락 주의",
        "meaning": "Beware of a fall from height"
      },
      {
        "korean": "감전 주의",
        "meaning": "Electrical shock hazard"
      },
      {
        "korean": "주의",
        "meaning": "Caution"
      },
      {
        "korean": "위험",
        "meaning": "Danger"
      },
      {
        "korean": "출입금지",
        "meaning": "No entry"
      }
    ]
  }
];
