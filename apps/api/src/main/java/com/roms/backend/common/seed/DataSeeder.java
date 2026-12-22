package com.roms.backend.common.seed;

import com.roms.backend.category.entity.Category;
import com.roms.backend.category.repository.CategoryRepository;
import com.roms.backend.common.config.AppProperties;
import com.roms.backend.food.entity.Food;
import com.roms.backend.food.repository.FoodRepository;
import com.roms.backend.table.entity.DiningTable;
import com.roms.backend.table.repository.DiningTableRepository;
import com.roms.backend.user.entity.Role;
import com.roms.backend.user.entity.RoleName;
import com.roms.backend.user.entity.User;
import com.roms.backend.user.repository.RoleRepository;
import com.roms.backend.user.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

/** Tạo dữ liệu ban đầu. Chạy lại nhiều lần không tạo trùng. */
@Slf4j
@Component
@RequiredArgsConstructor
public class DataSeeder implements ApplicationRunner {

    private static final String DEMO_ADMIN_PASSWORD = "Admin@123";

    private final AppProperties properties;
    private final RoleRepository roleRepository;
    private final UserRepository userRepository;
    private final CategoryRepository categoryRepository;
    private final FoodRepository foodRepository;
    private final DiningTableRepository tableRepository;
    private final PasswordEncoder passwordEncoder;

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        seedRole(RoleName.ADMIN, "Quản trị hệ thống");
        seedRole(RoleName.WAITER, "Nhân viên phục vụ");
        seedRole(RoleName.KITCHEN, "Nhân viên bếp");
        seedAdmin();
        if (properties.seed().demoData()) {
            seedDemoStaff();
            seedDemoMenu();
            seedDemoTables();
        }
    }

    private void seedRole(RoleName name, String description) {
        if (roleRepository.findByName(name).isEmpty()) {
            roleRepository.save(Role.builder().name(name).description(description).build());
        }
    }

    private void seedAdmin() {
        if (userRepository.existsByRolesName(RoleName.ADMIN)) {
            return;
        }
        String password = properties.admin().password();
        if (!StringUtils.hasText(password)) {
            if (!properties.seed().demoData()) {
                log.warn("Chưa có tài khoản admin nào. Đặt biến ADMIN_PASSWORD rồi khởi động lại để tạo.");
                return;
            }
            password = DEMO_ADMIN_PASSWORD;
        }
        createUser(properties.admin().username(), password, "Quản trị viên", RoleName.ADMIN);
    }

    private void seedDemoStaff() {
        createUser("waiter", "Waiter@123", "Nguyễn Phục Vụ", RoleName.WAITER);
        createUser("kitchen", "Kitchen@123", "Trần Đầu Bếp", RoleName.KITCHEN);
    }

    private void createUser(String username, String password, String fullName, RoleName roleName) {
        if (userRepository.existsByUsername(username)) {
            return;
        }
        Role role = roleRepository.findByName(roleName).orElseThrow();
        userRepository.save(User.builder()
                .username(username)
                .passwordHash(passwordEncoder.encode(password))
                .fullName(fullName)
                .roles(new HashSet<>(Set.of(role)))
                .build());
        log.info("Created {} account \"{}\"", roleName, username);
    }

    private void seedDemoMenu() {
        if (categoryRepository.count() > 0) {
            return;
        }
        Category starters = category("Khai vị", "Món nhẹ mở đầu bữa ăn");
        food(starters, "Gỏi cuốn tôm thịt", 45_000, "Tôm, thịt ba chỉ, bún và rau thơm cuốn bánh tráng, chấm tương đậu");
        food(starters, "Chả giò", 55_000, "Chả giò chiên giòn nhân thịt, miến và nấm mèo, 6 cuốn");
        food(starters, "Gỏi ngó sen tôm thịt", 75_000, "Ngó sen giòn trộn tôm, thịt và đậu phộng rang");

        Category mains = category("Món chính", "Cơm, bún, phở");
        food(mains, "Phở bò tái nạm", 65_000, "Nước dùng ninh xương 12 tiếng, bò tái và nạm");
        food(mains, "Bún chả Hà Nội", 70_000, "Chả nướng than hoa, bún tươi và nước mắm chua ngọt");
        food(mains, "Cơm tấm sườn bì chả", 68_000, "Sườn nướng, bì, chả trứng, ăn kèm đồ chua");
        food(mains, "Bún bò Huế", 70_000, "Bắp bò, giò heo, nước dùng sả và mắm ruốc");
        food(mains, "Bò lúc lắc", 145_000, "Thăn bò xào lửa lớn với ớt chuông, kèm khoai tây chiên");
        food(mains, "Cơm chiên hải sản", 95_000, "Tôm, mực và trứng, cơm chiên tơi hạt");

        Category soups = category("Canh & Lẩu", null);
        food(soups, "Canh chua cá lóc", 110_000, "Cá lóc nấu me, thơm, bạc hà và rau om");
        food(soups, "Lẩu thái hải sản", 320_000, "Vị chua cay, dành cho 3-4 người");

        Category desserts = category("Tráng miệng", null);
        food(desserts, "Chè khúc bạch", 40_000, "Khúc bạch hạnh nhân, nhãn và nước đường phèn");
        food(desserts, "Bánh flan", 25_000, "Flan trứng sữa, cà phê đắng nhẹ");

        Category drinks = category("Đồ uống", "Cà phê, trà và nước ép");
        food(drinks, "Cà phê sữa đá", 32_000, "Cà phê phin Robusta với sữa đặc");
        food(drinks, "Trà đào cam sả", 45_000, "Trà đen, đào miếng, cam và sả tươi");
        food(drinks, "Nước chanh dây", 38_000, "Chanh dây tươi, ít đường");
        food(drinks, "Trà đá", 5_000, null);
    }

    private Category category(String name, String description) {
        return categoryRepository.save(Category.builder().name(name).description(description).build());
    }

    private void food(Category category, String name, long price, String description) {
        foodRepository.save(Food.builder().category(category).name(name).price(BigDecimal.valueOf(price))
                .description(description).build());
    }

    private void seedDemoTables() {
        if (tableRepository.count() > 0) {
            return;
        }
        String[] numbers = {"A01", "A02", "A03", "A04", "B01", "B02", "B03", "B04"};
        for (String number : numbers) {
            tableRepository.save(DiningTable.builder()
                    .tableNumber(number)
                    .capacity(number.startsWith("A") ? 4 : 8)
                    .qrToken(UUID.randomUUID().toString())
                    .build());
        }
    }
}
