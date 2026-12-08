package Eojinn.FC1878.community.post;

import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

/** 게시글 이미지 (sortOrder 순서대로 보여 줌) */
@Entity
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class PostImage {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "post_id")
    private Post post;

    @Column(nullable = false, length = 300)
    private String url;

    @Column(nullable = false)
    private int sortOrder;

    /** 글 첨부 이미지 한 장 만들기 (sortOrder: 보여 줄 순서) */
    static PostImage of(Post post, String url, int sortOrder) {
        PostImage i = new PostImage();
        i.post = post;
        i.url = url;
        i.sortOrder = sortOrder;
        return i;
    }
}
