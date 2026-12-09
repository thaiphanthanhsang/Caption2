-- OfficeHours DEMO ONLY. Run AFTER backend Flyway V1..V18 on a NEW database.
-- psql -v ON_ERROR_STOP=1 -d officehours_demo -f database/demo-data.sql
-- All ten accounts use OfficeHours@2026 (BCrypt cost10, no pgcrypto needed).
-- Atomic, repeatable without resetting passwords or changes made in the UI.
BEGIN;
SET LOCAL TIME ZONE 'Asia/Ho_Chi_Minh';
SELECT pg_advisory_xact_lock(704002040);
CREATE TABLE IF NOT EXISTS officehours_demo_seed (
    version varchar(40) PRIMARY KEY,
    anchor_date date NOT NULL,
    seeded_at timestamptz NOT NULL DEFAULT now()
);
DO $demo$
DECLARE
    monday date := date_trunc('week', now() AT TIME ZONE 'Asia/Ho_Chi_Minh')::date;
    term uuid := md5('officehours-demo-v1:semester')::uuid;
    admin_id uuid := md5('officehours-demo-v1:admin')::uuid;
    pass text := '$2a$10$EnmzLZhzou7WPldShJYY.u8awR.tbIW4Ov6R7shA6ceECoc2quTEu';
BEGIN
    IF EXISTS (SELECT 1 FROM officehours_demo_seed WHERE version='demo-v1') THEN
        RAISE NOTICE 'demo-v1 already loaded: keeping dates, passwords and all existing data.';
        RETURN;
    END IF;
    IF NOT EXISTS (SELECT 1 FROM flyway_schema_history WHERE version='18' AND success) THEN
        RAISE EXCEPTION 'Start backend first: Flyway V18 must finish before loading demo data.';
    END IF;
    IF EXISTS (SELECT 1 FROM users) OR EXISTS (SELECT 1 FROM semesters) THEN
        RAISE EXCEPTION 'Demo seed requires a fresh database (users/semesters empty). Existing data was not changed.';
    END IF;

    INSERT INTO users(id,email,password_hash,full_name,role,department,created_at)
    VALUES(admin_id,'admin@officehours.test',pass,'Quản trị OfficeHours','ADMIN','Administration',(monday-28)::timestamptz);
    INSERT INTO users(id,email,password_hash,full_name,role,department,created_at)
    SELECT md5('officehours-demo-v1:lecturer:'||n)::uuid,
           'lecturer'||CASE WHEN n=1 THEN '' ELSE n::text END||'@officehours.test',pass,
           (ARRAY['Nguyễn Minh Anh','Trần Hoàng Nam','Lê Thảo Linh'])[n], 'LECTURER',
           CASE WHEN n=3 THEN 'Business' ELSE 'Computer Science' END,(monday-28)::timestamptz
    FROM generate_series(1,3) n;
    INSERT INTO lecturer_profiles(user_id,slug,blurb,specialty)
    SELECT md5('officehours-demo-v1:lecturer:'||n)::uuid,'demo-lecturer-'||n,
           'Giảng viên mẫu — tư vấn học tập và định hướng đồ án.',
           (ARRAY['Algorithms & Capstone','Software Engineering','Business & Research'])[n]
    FROM generate_series(1,3) n;
    INSERT INTO users(id,email,password_hash,full_name,role,department,created_at)
    SELECT md5('officehours-demo-v1:student:'||n)::uuid,
           'student'||CASE WHEN n=1 THEN '' ELSE n::text END||'@officehours.test',pass,
           (ARRAY['Phạm Gia Bảo','Nguyễn Ngọc Mai','Trần Đức Huy','Võ Thanh Hà','Đặng Quang Minh','Bùi Khánh An'])[n],
           'STUDENT',CASE WHEN n=6 THEN 'Business' ELSE 'Computer Science' END,(monday-28)::timestamptz
    FROM generate_series(1,6) n;
    INSERT INTO semesters(id,name,start_date,end_date,is_active)
    VALUES(term,'OfficeHours Demo '||to_char(monday,'YYYY-MM-DD'),monday-28,monday+84,true);

    -- Busy blocks do not overlap the Monday/Wednesday/Friday office hours.
    INSERT INTO schedule_entries(id,user_id,semester_id,title,day_of_week,start_time,end_time,room,source)
    SELECT md5('officehours-demo-v1:busy:'||id)::uuid,id,term,
           CASE WHEN role='LECTURER' THEN 'Lịch giảng dạy mẫu' ELSE 'Lịch học mẫu' END,
           2,'13:00','15:00','B08-213','MANUAL'
    FROM users WHERE role IN ('STUDENT','LECTURER');
    INSERT INTO availability_rules(id,lecturer_id,semester_id,day_of_week,start_time,end_time,
                                   slot_minutes,effective_from,effective_to,capacity,meeting_url)
    SELECT md5('officehours-demo-v1:rule:'||n||':'||d)::uuid,
           md5('officehours-demo-v1:lecturer:'||n)::uuid,term,d,'09:00','11:00',30,monday-28,monday+84,
           (ARRAY[1,4,2])[n], 'https://example.com/officehours-demo-'||n
    FROM generate_series(1,3) n CROSS JOIN unnest(ARRAY[1,3,5]) d;
    INSERT INTO slots(id,lecturer_id,rule_id,start_at,end_at,capacity,meeting_url)
    SELECT md5('officehours-demo-v1:slot:'||n||':'||day::date||':'||part)::uuid,
           md5('officehours-demo-v1:lecturer:'||n)::uuid,
           md5('officehours-demo-v1:rule:'||n||':'||extract(isodow FROM day)::int)::uuid,
           (day::date + time '09:00' + part*interval '30 minutes') AT TIME ZONE 'Asia/Ho_Chi_Minh',
           (day::date + time '09:30' + part*interval '30 minutes') AT TIME ZONE 'Asia/Ho_Chi_Minh',
           (ARRAY[1,4,2])[n], 'https://example.com/officehours-demo-'||n
    FROM generate_series(1,3) n CROSS JOIN generate_series(monday-14,monday+56,interval '1 day') day
         CROSS JOIN generate_series(0,3) part
    WHERE extract(isodow FROM day) IN (1,3,5);

    -- A future ADD exception demonstrates a source beyond recurring rules.
    INSERT INTO availability_exceptions(id,lecturer_id,exception_date,type,start_time,end_time,capacity,reason)
    VALUES(md5('officehours-demo-v1:add')::uuid,md5('officehours-demo-v1:lecturer:1')::uuid,
           monday+8,'ADD','15:00','15:30',2,'Buổi tư vấn bổ sung');
    INSERT INTO slots(id,lecturer_id,exception_id,start_at,end_at,capacity)
    VALUES(md5('officehours-demo-v1:add-slot')::uuid,md5('officehours-demo-v1:lecturer:1')::uuid,
           md5('officehours-demo-v1:add')::uuid,(monday+8+time '15:00') AT TIME ZONE 'Asia/Ho_Chi_Minh',
           (monday+8+time '15:30') AT TIME ZONE 'Asia/Ho_Chi_Minh',2);

    CREATE TEMP TABLE demo_booking_specs(label text, lecturer int, day_offset int, part int, student int, state booking_status) ON COMMIT DROP;
    INSERT INTO demo_booking_specs VALUES
      ('completed',1,-7,0,1,'COMPLETED'),('no-show',2,-7,2,2,'NO_SHOW'),
      ('cancelled',1,7,0,3,'CANCELLED'),('declined',1,7,1,4,'DECLINED'),
      ('confirmed',1,7,2,1,'CONFIRMED'),('pending',1,7,3,5,'PENDING'),
      ('group',2,7,0,2,'CONFIRMED');
    INSERT INTO bookings(id,slot_id,student_id,semester_id,status,is_group,topic,created_at,
                         confirmed_at,cancelled_at,cancelled_by,decline_reason)
    SELECT md5('officehours-demo-v1:booking:'||label)::uuid,
           md5('officehours-demo-v1:slot:'||lecturer||':'||(monday+day_offset)||':'||part)::uuid,
           md5('officehours-demo-v1:student:'||student)::uuid,term,state,label='group',
           CASE WHEN label='group' THEN 'Thảo luận đồ án theo nhóm' ELSE 'Tư vấn mẫu: '||label END,
           (monday-14)::timestamptz,
           CASE WHEN state IN ('CONFIRMED','COMPLETED','NO_SHOW') THEN (monday-10)::timestamptz END,
           CASE WHEN state='CANCELLED' THEN (monday-1)::timestamptz END,
           CASE WHEN state='CANCELLED' THEN admin_id END,
           CASE WHEN state='DECLINED' THEN 'Vui lòng chọn buổi khác' END
    FROM demo_booking_specs;
    INSERT INTO booking_participants(booking_id,student_id)
    SELECT md5('officehours-demo-v1:booking:group')::uuid,md5('officehours-demo-v1:student:'||n)::uuid
    FROM generate_series(3,4) n;
    INSERT INTO meeting_records(booking_id,attended,notes,recorded_at)
    SELECT md5('officehours-demo-v1:booking:'||label)::uuid,state='COMPLETED',
           CASE WHEN state='COMPLETED' THEN 'Đã trao đổi tiến độ và hướng nghiên cứu.' ELSE 'Sinh viên vắng mặt.' END,
           (monday-6)::timestamptz
    FROM demo_booking_specs WHERE state IN ('COMPLETED','NO_SHOW');

    INSERT INTO recurring_bookings(id,student_id,lecturer_id,semester_id,day_of_week,start_time,end_time,created_at)
    VALUES(md5('officehours-demo-v1:series')::uuid,md5('officehours-demo-v1:student:6')::uuid,
           md5('officehours-demo-v1:lecturer:3')::uuid,term,3,'10:30','11:00',now());
    INSERT INTO bookings(id,slot_id,student_id,semester_id,status,topic,recurring_booking_id)
    SELECT md5('officehours-demo-v1:occurrence:'||week)::uuid,
           md5('officehours-demo-v1:slot:3:'||(monday+week*7+2)||':3')::uuid,
           md5('officehours-demo-v1:student:6')::uuid,term,'PENDING','Tư vấn định kỳ — kế hoạch học tập',
           md5('officehours-demo-v1:series')::uuid FROM generate_series(1,3) week;
    UPDATE slots SET status='FULL' WHERE id IN (SELECT slot_id FROM bookings WHERE status='CONFIRMED');

    -- Audit depicts the seeded state explicitly; no invented automated allocation run.
    INSERT INTO booking_events(booking_id,actor_id,action,to_status,occurred_at,reason)
    SELECT id,student_id,'REQUESTED','PENDING',created_at,'Demo fixture: requested'
    FROM bookings;
    INSERT INTO booking_events(booking_id,actor_id,action,from_status,to_status,occurred_at,reason)
    SELECT id,lecturer_id,'CONFIRMED','PENDING','CONFIRMED',confirmed_at,'Demo fixture: confirmed'
    FROM bookings WHERE confirmed_at IS NOT NULL;
    INSERT INTO booking_events(booking_id,actor_id,action,from_status,to_status,occurred_at,reason)
    SELECT b.id,CASE WHEN b.status='CANCELLED' THEN admin_id ELSE b.lecturer_id END,b.status::text,
           CASE WHEN b.status IN ('COMPLETED','NO_SHOW') THEN 'CONFIRMED'::booking_status ELSE 'PENDING'::booking_status END,
           b.status,COALESCE(b.cancelled_at,m.recorded_at,(monday-1)::timestamptz),'Demo fixture: '||b.status::text
    FROM bookings b LEFT JOIN meeting_records m ON m.booking_id=b.id
    WHERE b.status IN ('COMPLETED','NO_SHOW','CANCELLED','DECLINED');

    INSERT INTO waitlist_entries(id,slot_id,student_id,status,requested_at)
    SELECT md5('officehours-demo-v1:waitlist:'||n)::uuid,b.slot_id,
           md5('officehours-demo-v1:student:'||n)::uuid,'WAITING',now()-n*interval '1 hour'
    FROM bookings b CROSS JOIN generate_series(3,4) n
    WHERE b.id=md5('officehours-demo-v1:booking:confirmed')::uuid;
    INSERT INTO waitlist_events(waitlist_entry_id,actor_id,action,to_status,offer_version,occurred_at)
    SELECT id,student_id,'JOINED','WAITING',0,requested_at FROM waitlist_entries;
    INSERT INTO notifications(user_id,type,payload,dedup_key)
    SELECT b.student_id,CASE WHEN b.status='CONFIRMED' THEN 'booking.confirmed' ELSE 'booking.pending' END,
           jsonb_build_object('bookingId',b.id,'lecturerName',u.full_name,'studentName',s.full_name,'startAt',sl.start_at,'endAt',sl.end_at),
           'demo-v1:booking:'||b.id
    FROM bookings b JOIN users u ON u.id=b.lecturer_id JOIN users s ON s.id=b.student_id JOIN slots sl ON sl.id=b.slot_id
    WHERE b.status IN ('CONFIRMED','PENDING');
    -- Historical fixture inbox entries intentionally have no pending email jobs.
    INSERT INTO officehours_demo_seed(version,anchor_date) VALUES('demo-v1',monday);
    RAISE NOTICE 'Demo ready. Ten accounts, semester %, slots %, bookings %, waitlist %.',monday,
      (SELECT count(*) FROM slots),(SELECT count(*) FROM bookings),(SELECT count(*) FROM waitlist_entries);
END;
$demo$;
COMMIT;
