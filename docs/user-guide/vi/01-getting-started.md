## Bắt đầu {#getting-started}

Access Tech Screen Reader là trình đọc màn hình cho Android. Access Tech Screen Reader đọc nội dung trên màn hình bằng tính năng chuyển văn bản thành lời nói, phát âm thanh và rung, đồng thời thay đổi cách hoạt động của cử chỉ chạm để bạn có thể dùng thiết bị mà không cần nhìn màn hình. Access Tech Screen Reader cũng có thể hiển thị màn hình trên màn hình chữ nổi và nhận dữ liệu nhập từ bàn phím chữ nổi trên màn hình hoặc bàn phím vật lý.

### Thiết bị và phiên bản Android {#getting-started-devices}

Access Tech Screen Reader chạy trên:

- Điện thoại và máy tính bảng chạy Android 8 trở lên.
- Đồng hồ Wear OS. Xem [](#devices-watch).
- Android TV và Google TV. Xem [](#devices-tv).

Một số tính năng cần phiên bản Android mới hơn, và một số cần Shizuku hoặc root. Shizuku và root cấp cho Access Tech Screen Reader các quyền mà Android chỉ cấp qua adb. Các mục mô tả những tính năng đó có ghi rõ điều này. Xem [](#updates-shizuku). SandFly Pro là gói thuê bao bổ sung các tính năng AI. Xem [](#pro).

### Cài đặt Access Tech Screen Reader {#getting-started-install}

Access Tech Screen Reader được phát hành dưới dạng tệp APK trên [trang bản phát hành Access Tech Screen Reader](https://github.com/prasanththonikkuzhiyil-png/access-tech-hub/releases/latest). `AccessTechScreenReader.apk` dành cho điện thoại, máy tính bảng và TV, còn `sandfly-wear.apk` dành cho đồng hồ.

Để cài đặt Access Tech Screen Reader trên điện thoại hoặc máy tính bảng:

1. Trên điện thoại, mở [bản phát hành mới nhất](https://github.com/prasanththonikkuzhiyil-png/access-tech-hub/releases/latest) trong trình duyệt.
2. Tải `AccessTechScreenReader.apk` xuống.
3. Mở tệp đã tải xuống.
4. Nếu Android yêu cầu, cho phép trình duyệt hoặc trình quản lý tệp cài đặt ứng dụng, sau đó quay lại và mở lại tệp.
5. Chọn **Cài đặt**.

Access Tech Screen Reader được cài đặt thành một ứng dụng riêng, với chế độ cài đặt riêng, bên cạnh mọi trình đọc màn hình khác trên thiết bị. Sau đó, Access Tech Screen Reader tự cài đặt các bản cập nhật. Xem [](#updates).

Lưu ý: Trên Android 13 trở lên, Android có thể chặn các dịch vụ hỗ trợ tiếp cận được cài đặt từ trình duyệt hoặc trình quản lý tệp. Nếu không bật được Access Tech Screen Reader trong phần cài đặt hỗ trợ tiếp cận, hãy mở thông tin ứng dụng của Access Tech Screen Reader trong phần cài đặt Android, mở trình đơn **Tùy chọn khác** và chọn **Cho phép chế độ cài đặt bị hạn chế**. Tên của các mục này có thể khác trên một số điện thoại.

### Bật Access Tech Screen Reader {#getting-started-turn-on}

Tắt mọi trình đọc màn hình khác trước khi bật Access Tech Screen Reader. Nếu hai trình đọc màn hình cùng bật, cả hai đều đọc màn hình và cả hai đều xử lý cử chỉ.

1. Mở ứng dụng **Cài đặt** của Android.
2. Chuyển đến **Hỗ trợ tiếp cận**. Trên một số điện thoại, Access Tech Screen Reader nằm trong mục con như **Ứng dụng đã cài đặt** hoặc **Ứng dụng đã tải xuống**.
3. Chọn **Access Tech Screen Reader**.
4. Bật nút chuyển, sau đó xác nhận.

Access Tech Screen Reader đọc "Access Tech Screen Reader đang bật". Lần đầu tiên, Access Tech Screen Reader mở hộp thoại bố cục cử chỉ và phần hướng dẫn. Xem [](#getting-started-first-start).

#### Bật và tắt Access Tech Screen Reader bằng phím tắt hỗ trợ tiếp cận {#getting-started-shortcut}

Android có thể bật và tắt Access Tech Screen Reader bằng phím tắt hỗ trợ tiếp cận, chẳng hạn như giữ cả hai phím âm lượng trong vài giây, hoặc bằng nút hỗ trợ tiếp cận. Để thiết lập phím tắt, chuyển đến **Cài đặt** > **Hỗ trợ tiếp cận** > **Access Tech Screen Reader** trong phần cài đặt Android và bật phím tắt cho Access Tech Screen Reader. Các phím tắt có sẵn tùy thuộc vào phiên bản Android và điện thoại.

### Những gì xảy ra trong lần đầu tiên {#getting-started-first-start}

Lần đầu tiên Access Tech Screen Reader được bật, Access Tech Screen Reader mở các màn hình sau theo thứ tự:

1. Hộp thoại **Chọn cử chỉ**, trên thiết bị có màn hình cảm ứng. Xem [](#getting-started-gesture-layout).
2. Phần hướng dẫn về Access Tech Screen Reader. Xem [](#getting-started-tutorial).

Nếu bạn đã dùng phiên bản Access Tech Screen Reader cũ hơn, Access Tech Screen Reader mở các trang về tính năng mới của bản cập nhật thay cho phần hướng dẫn. Xem [](#getting-started-new-features).

Nếu Backtalk Aaron đã được cài đặt, trước tiên Access Tech Screen Reader sao chép chế độ cài đặt và nhãn tùy chỉnh của Backtalk Aaron. Xem [](#getting-started-backtalk).

#### Chọn bố cục cử chỉ {#getting-started-gesture-layout}

Hộp thoại **Chọn cử chỉ** có hai nút:

- **Cử chỉ Access Tech Screen Reader**: các cử chỉ mặc định của Access Tech Screen Reader. Cử chỉ vuốt bằng hai ngón tay được chuyển đến ứng dụng, nơi chúng cuộn nội dung.
- **Cử chỉ VoiceOver**: các cử chỉ giống VoiceOver trên iPhone. Cử chỉ vuốt bằng hai ngón tay chạy lệnh Access Tech Screen Reader, chẳng hạn như đọc từ đầu màn hình.

Đóng hộp thoại mà không chọn sẽ chọn cử chỉ Access Tech Screen Reader. Nếu bạn rời hộp thoại bằng nút Màn hình chính, hộp thoại mở lại vào lần tiếp theo Access Tech Screen Reader khởi động. Phần hướng dẫn mở sau khi bạn chọn và dạy các cử chỉ của bố cục bạn đã chọn.

Để thay đổi bố cục sau này, chuyển đến **Cử chỉ** > **Bố cục cử chỉ**. Xem [](#gestures).

#### Phần hướng dẫn về Access Tech Screen Reader {#getting-started-tutorial}

Phần hướng dẫn về Access Tech Screen Reader dạy các cử chỉ cơ bản bằng các bài học mà bạn thực hành trên màn hình. Phần hướng dẫn mở lần đầu tiên Access Tech Screen Reader được bật. Để mở lại, chuyển đến **Trợ giúp và phản hồi** > **Hướng dẫn về Access Tech Screen Reader**, hoặc dùng lệnh **Mở hướng dẫn**.

Phần hướng dẫn có 16 bài học trong năm chương:

- **Cơ bản**: Chào mừng, Khám phá bằng cách chạm, Di chuyển giữa các mục, Kích hoạt mục, Tạm dừng lời nói.
- **Đọc**: Chế độ điều khiển chức năng đọc, Đầu đề, Đọc liên tục.
- **Chế độ điều khiển và văn bản**: Cuộn danh sách, Thanh trượt, Thao tác, Nhập.
- **Di chuyển**: Quay lại, Màn hình chính và thông báo, Trình đơn Access Tech Screen Reader, Lệnh hữu ích.
- **Thực hành**: Thực hành cử chỉ.

Mỗi bài học đưa ra một chỉ dẫn, chờ đến khi bạn thực hiện xong bằng cử chỉ của mình, sau đó đưa ra chỉ dẫn tiếp theo. Chỉ dẫn là mục đầu tiên sau tên bài học. Access Tech Screen Reader đọc từng chỉ dẫn, kể cả khi âm thanh khác đang phát, và đọc lại chỉ dẫn sau 25 giây không có cử chỉ hoặc thao tác chạm, tối đa ba lần. Các chỉ dẫn nêu tên cử chỉ được chỉ định cho từng thao tác trong phần cài đặt cử chỉ của bạn. Nếu một thao tác không có cử chỉ, bước đó nêu rõ điều này, và **Bỏ qua bước** chuyển tiếp mà không cần thao tác đó.

Khi hoàn tất một bài học, Access Tech Screen Reader đọc cử chỉ bắt đầu bài học tiếp theo và di chuyển tiêu điểm đến **Bài học tiếp theo**, theo sau là tên bài học. Bài học cuối cùng có **Hoàn tất hướng dẫn**.

Trong một bài học, các cử chỉ có thể rời khỏi phần hướng dẫn, chẳng hạn như Quay lại, Màn hình chính, ứng dụng gần đây và thông báo, không rời khỏi phần hướng dẫn. Access Tech Screen Reader đọc việc mà cử chỉ đó lẽ ra đã thực hiện. Tắt lời nói và tạm dừng Access Tech Screen Reader cũng hoạt động như vậy. Quay lại vẫn đóng bàn phím và trình đơn. Để chọn bài học khác hoặc rời khỏi phần hướng dẫn, dùng **Mục lục**. **Mục lục** liệt kê các bài học, cho biết bài nào đã xong và mở bất kỳ bài nào. **Đóng hướng dẫn** trong **Mục lục** đóng phần hướng dẫn.

Phần hướng dẫn chỉ tự mở vào lần đầu tiên Access Tech Screen Reader khởi động. Khi mở lại, phần hướng dẫn bắt đầu ở bài học bạn đang học, hoặc ở bài học tiếp theo nếu bài đó đã xong.

Trong **Thực hành cử chỉ**, mỗi cử chỉ đọc tên của cử chỉ và lệnh được chỉ định cho cử chỉ đó, nhưng không chạy lệnh. Di chuyển đến mục tiếp theo và mục trước, và kích hoạt vẫn hoạt động để bạn có thể đến **Kết thúc thực hành**. Để mở trực tiếp bài học này, dùng **Trợ giúp và phản hồi** > **Thực hành cử chỉ**, hoặc **Thực hành cử chỉ** ở đầu màn hình **Cử chỉ**.

Lưu ý: Phần hướng dẫn chỉ nhận các cử chỉ mà Access Tech Screen Reader nhận dạng. Nếu **Điều khiển cử chỉ trong Access Tech Screen Reader** tắt trong **Chế độ cài đặt cho nhà phát triển**, Android nhận dạng cử chỉ, và các cử chỉ điều hướng của Android có thể rời khỏi phần hướng dẫn. Các bài học về thanh trượt và thao tác cần **Chế độ điều khiển chức năng đọc** > **Tự động đổi chế độ điều khiển chức năng đọc**, tùy chọn này bật theo mặc định.

#### Hướng dẫn dùng bàn phím {#getting-started-keyboard-tutorial}

Trên thiết bị có bàn phím vật lý và không có màn hình cảm ứng, lần đầu tiên Access Tech Screen Reader mở **Hướng dẫn về bàn phím Access Tech Screen Reader**. Phần này dạy các phím tắt trong sơ đồ phím của bạn qua 15 bài học, bao gồm **Danh sách phím tắt**, **Chế độ duyệt web** cho trang web và **Thực hành bàn phím**. Khi thiết bị có cả màn hình cảm ứng và bàn phím vật lý, **Hướng dẫn về Access Tech Screen Reader** mở hộp thoại với **Hướng dẫn dùng màn hình cảm ứng** và **Hướng dẫn dùng bàn phím**. Xem [](#keyboards).

Đồng hồ và TV có phần hướng dẫn riêng. Xem [](#devices).

#### Trang tính năng mới {#getting-started-new-features}

Sau một bản cập nhật có thêm tính năng, Access Tech Screen Reader mở các trang mô tả các tính năng đó vào lần khởi động tiếp theo. Để đọc lại, chọn **Tính năng mới trong Access Tech Screen Reader** ở đầu màn hình cài đặt Access Tech Screen Reader chính.

### Cử chỉ cơ bản {#getting-started-basics}

Đây là các cử chỉ của bố cục Access Tech Screen Reader. Bố cục VoiceOver chỉ định một số cử chỉ khác. Để xem mọi cử chỉ mặc định, xem [](#appendix-gestures). Để thay đổi cử chỉ, xem [](#gestures).

- **Khám phá bằng cách chạm**: Di chuyển một ngón tay trên màn hình. Access Tech Screen Reader đọc mục dưới ngón tay.
- **Di chuyển đến mục tiếp theo hoặc mục trước**: Vuốt sang phải hoặc vuốt sang trái.
- **Kích hoạt mục**: Nhấn đúp vào bất kỳ đâu trên màn hình. Nhấn đúp và giữ để chạm và giữ mục.
- **Cuộn**: Vuốt lên hoặc xuống bằng hai ngón tay. Access Tech Screen Reader cũng cuộn danh sách khi bạn vuốt qua mục cuối cùng trên màn hình.
- **Dừng lời nói**: Nhấn bằng hai ngón tay. Nhấn lại bằng hai ngón tay để tiếp tục. Nhấn đúp bằng ba ngón tay để tắt và bật lời nói.
- **Chế độ điều khiển chức năng đọc**: Vuốt xuống bằng ba ngón tay, hoặc xoay hai ngón tay theo chiều kim đồng hồ trên màn hình, để chọn chế độ điều khiển chức năng đọc tiếp theo, chẳng hạn như **Từ**, **Đầu đề** hoặc **Tốc độ lời nói**. Vuốt lên bằng ba ngón tay, hoặc xoay hai ngón tay ngược chiều kim đồng hồ, để chọn chế độ trước. Sau đó vuốt xuống hoặc lên để di chuyển theo mục đã chọn hoặc thay đổi chế độ cài đặt đã chọn. Xem [](#reading).
- **Trình đơn Access Tech Screen Reader**: Nhấn bằng ba ngón tay, vuốt lên rồi sang phải, hoặc vuốt xuống rồi sang phải. Xem [](#commands).
- **Quay lại**: Vuốt xuống rồi sang trái, hoặc chà qua lại bằng hai ngón tay.
- **Màn hình chính**: Vuốt lên rồi sang trái, hoặc vuốt lên từ cạnh dưới.
- **Ứng dụng gần đây**: Vuốt sang trái rồi lên trên.
- **Thông báo**: Vuốt sang phải rồi xuống dưới.
- **Tìm kiếm trên màn hình**: Vuốt sang trái rồi xuống dưới.

Để biết cách Access Tech Screen Reader đọc và cách di chuyển qua văn bản, danh sách và trang web, xem [](#reading) và [](#web).

### Mở phần cài đặt Access Tech Screen Reader {#getting-started-settings}

Để mở phần cài đặt Access Tech Screen Reader, thực hiện một trong các thao tác sau:

- Mở **Access Tech Screen Reader** trong danh sách ứng dụng của thiết bị. Biểu tượng ứng dụng mở phần cài đặt dù Access Tech Screen Reader đang bật hay tắt, nên bạn có thể thay đổi chế độ cài đặt trước khi bật Access Tech Screen Reader.
- Chọn **Cài đặt Access Tech Screen Reader** trong Trình đơn Access Tech Screen Reader.
- Trong phần cài đặt Android, chuyển đến **Hỗ trợ tiếp cận** > **Access Tech Screen Reader** > **Cài đặt**.

Màn hình cài đặt chính liệt kê các màn hình cài đặt: Lời nói, Độ chi tiết, Âm thanh và kiểu rung, Đầu ra âm thanh, Chạm, Cử chỉ, Phím tắt, Phím âm lượng, Lệnh, Chế độ điều khiển chức năng đọc, Trình đơn Access Tech Screen Reader, Trình đơn tuỳ chỉnh, Macro, Lệnh thoại, Điều hướng, Nhập, Chữ nổi, Hiển thị, Thông báo, Dịch, Mô tả hình ảnh và màn hình, Dịch vụ AI, SandFly Pro, Tập lệnh, Nhãn tùy chỉnh, Cài đặt nhanh, Tổng quan, Tạm dừng và tắt, Hồ sơ cài đặt, Sao lưu và khôi phục, Cập nhật và cài đặt, Shizuku và root, Trợ giúp và phản hồi và Chế độ cài đặt cho nhà phát triển. Một số màn hình không xuất hiện trên đồng hồ và TV, hoặc trên thiết bị thiếu phần cứng mà tính năng cần.

#### Tìm kiếm trong phần cài đặt {#getting-started-search}

**Tìm kiếm**, ở đầu màn hình cài đặt chính, tìm các chế độ cài đặt và lệnh trên mọi màn hình cài đặt.

1. Chọn **Tìm kiếm**.
2. Nhập một hoặc nhiều từ, sau đó tìm kiếm.
3. Chọn một kết quả.

Một kết quả chứa mọi từ bạn đã nhập trong tiêu đề hoặc nội dung mô tả, kể cả bên trong một từ. Chữ hoa, chữ thường và dấu được bỏ qua. Mỗi kết quả hiển thị tiêu đề và các màn hình, danh mục dẫn đến kết quả đó, chẳng hạn như **Lời nói** > **Dừng lời nói**. Chọn một chế độ cài đặt sẽ mở màn hình của chế độ cài đặt đó với tiêu điểm đặt trên chế độ cài đặt. Chọn một lệnh sẽ mở lệnh đó trong **Lệnh**.

Màn hình **Cử chỉ** và **Phím tắt** có **Tìm kiếm** riêng, tìm cử chỉ hoặc phím tắt theo tên hoặc theo lệnh được chỉ định.

### Hướng dẫn sử dụng {#getting-started-user-guide}

Hướng dẫn này mở từ **Trợ giúp và phản hồi** > **Hướng dẫn sử dụng** trong phần cài đặt Access Tech Screen Reader. Hướng dẫn bắt đầu bằng mục lục, và các đường liên kết trong văn bản chuyển đến các mục mà chúng nêu tên. Hướng dẫn hiển thị bằng ngôn ngữ của Access Tech Screen Reader. Các chương chưa được dịch sang ngôn ngữ đó hiển thị bằng tiếng Anh.

Hầu hết màn hình cài đặt Access Tech Screen Reader có **Trợ giúp** trong thanh ứng dụng, sau tiêu đề màn hình. **Trợ giúp** mở mục của hướng dẫn này về màn hình đó. Đường liên kết đến các mục khác trong mục đó mở các mục tương ứng, và **Quay lại mục lục** mở toàn bộ hướng dẫn.

### Chuyển từ Backtalk Aaron {#getting-started-backtalk}

Access Tech Screen Reader thay thế Backtalk Aaron. Backtalk Aaron không còn nhận bản cập nhật. Bản dựng cuối cùng của Backtalk Aaron cung cấp Access Tech Screen Reader dưới dạng bản cập nhật, với thông báo hoặc hộp thoại **Backtalk Aaron giờ là Access Tech Screen Reader**.

1. Trong Backtalk Aaron, nhấn vào thông báo cập nhật, hoặc chọn **Kiểm tra bản cập nhật**, sau đó chọn **Cài đặt**.
2. Access Tech Screen Reader được cài đặt bên cạnh Backtalk Aaron, và phần cài đặt hỗ trợ tiếp cận của Android mở ra.
3. Bật Access Tech Screen Reader. Access Tech Screen Reader sao chép chế độ cài đặt và nhãn tùy chỉnh của Backtalk Aaron, và Backtalk Aaron tự tắt.
4. Nhấn vào thông báo **Đã sao chép chế độ cài đặt từ Backtalk Aaron** để gỡ cài đặt Backtalk Aaron.

Access Tech Screen Reader nhận các bản phát hành ổn định. Để nhận cả bản dựng phát triển, bật **Cập nhật và cài đặt** > **Bản dựng phát triển**. Xem [](#updates-channels).

Các mô hình AI trên thiết bị không được sao chép. Tải lại các mô hình đó trong Access Tech Screen Reader. Xem [](#descriptions). Nếu bạn đã dùng bàn phím chữ nổi, hãy bật lại bàn phím đó cho Access Tech Screen Reader. Xem [](#braille).

Nếu bạn dùng phím tắt hỗ trợ tiếp cận, hãy cấp cho Access Tech Screen Reader quyền thay đổi chế độ cài đặt bảo mật trước khi bật Access Tech Screen Reader. Khi đó, Access Tech Screen Reader chuyển các phím tắt hỗ trợ tiếp cận và bàn phím chữ nổi từ Backtalk Aaron sang Access Tech Screen Reader. Từ máy tính, chạy:

```
adb shell pm grant io.github.aaron_gh.sandfly android.permission.WRITE_SECURE_SETTINGS
```

Nếu không có quyền này, hãy đặt lại phím tắt cho Access Tech Screen Reader trong phần cài đặt hỗ trợ tiếp cận của Android.

Để dùng tệp cài đặt được xuất từ Backtalk, xem [](#profiles).
